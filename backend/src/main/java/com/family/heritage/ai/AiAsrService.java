package com.family.heritage.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.family.heritage.ai.dto.AsrTaskVO;
import com.family.heritage.common.ResultCode;
import com.family.heritage.common.RoleType;
import com.family.heritage.config.AiProperties;
import com.family.heritage.dao.FamilyMemberDao;
import com.family.heritage.dao.MuseumItemDao;
import com.family.heritage.dao.MuseumMediaDao;
import com.family.heritage.entity.FamilyMemberDO;
import com.family.heritage.entity.MuseumItemDO;
import com.family.heritage.entity.MuseumMediaDO;
import com.family.heritage.exception.BizException;
import com.family.heritage.service.StorageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tencentcloudapi.asr.v20190614.AsrClient;
import com.tencentcloudapi.asr.v20190614.models.CreateRecTaskRequest;
import com.tencentcloudapi.asr.v20190614.models.CreateRecTaskResponse;
import com.tencentcloudapi.asr.v20190614.models.DescribeTaskStatusRequest;
import com.tencentcloudapi.asr.v20190614.models.DescribeTaskStatusResponse;
import com.tencentcloudapi.asr.v20190614.models.TaskStatus;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 博物馆音频转写：腾讯云录音文件识别（每月免费 10 小时，与 COS 同账号密钥）
 * 流程：签音频预签名 URL → CreateRecTask 异步任务 → 前端轮询 DescribeTask → 完成后幂等落库 transcript
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAsrService {

    private final MuseumItemDao museumItemDao;
    private final MuseumMediaDao museumMediaDao;
    private final FamilyMemberDao familyMemberDao;
    private final StorageService storageService;
    private final AiRateLimiter rateLimiter;
    private final AiTaskStore taskStore;
    private final AiProperties props;
    private final ObjectMapper mapper = new ObjectMapper();

    /** 发起转写，返回 taskId */
    public Long submit(Long userId, Long itemId) {
        AiProperties.Asr cfg = props.getAsr();
        if (!cfg.isEnabled()) {
            throw new BizException(ResultCode.PARAM_ERROR, "音频转写功能未开启");
        }
        if (!StringUtils.hasText(cfg.getSecretId()) || !StringUtils.hasText(cfg.getSecretKey())) {
            throw new BizException(ResultCode.PARAM_ERROR, "音频转写未配置腾讯云密钥");
        }
        MuseumItemDO item = museumItemDao.selectById(itemId);
        if (item == null) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND);
        }
        requireEditor(userId, item.getFamilyId());
        if (!"audio".equals(item.getType())) {
            throw new BizException(ResultCode.PARAM_ERROR, "仅音频藏品支持转写");
        }
        if (StringUtils.hasText(item.getTranscript())) {
            throw new BizException(ResultCode.PARAM_ERROR, "该音频已转写过");
        }
        if (!rateLimiter.allow("asr", userId, cfg.getDailyLimitPerUser())) {
            throw new BizException(ResultCode.PARAM_ERROR, "今日转写额度已用完，请明日再试");
        }
        MuseumMediaDO media = museumMediaDao.selectOne(new LambdaQueryWrapper<MuseumMediaDO>()
                .eq(MuseumMediaDO::getItemId, itemId)
                .eq(MuseumMediaDO::getFileType, "audio")
                .orderByAsc(MuseumMediaDO::getSortOrder)
                .last("LIMIT 1"));
        if (media == null || !StringUtils.hasText(media.getStorageKey())) {
            throw new BizException(ResultCode.PARAM_ERROR, "未找到音频文件");
        }
        String url = storageService.getAccessUrl(media.getStorageKey());
        if (!StringUtils.hasText(url) || !url.startsWith("http")) {
            throw new BizException(ResultCode.PARAM_ERROR, "音频转写需要对象存储（COS）支持，本地存储暂不支持");
        }
        CreateRecTaskRequest req = new CreateRecTaskRequest();
        // 识别引擎模型：16k 中文；SourceType=0 表示音频来源为 URL
        req.setEngineModelType(cfg.getEngineType());
        req.setSourceType(0L);
        req.setUrl(url);
        req.setResTextFormat(0L);
        req.setFilterPunc(1L);
        // 必填：声道数（16k 引擎仅支持单声道）
        req.setChannelNum(1L);
        try {
            CreateRecTaskResponse resp = buildClient(cfg).CreateRecTask(req);
            Long taskId = resp.getData().getTaskId();
            if (taskId == null) {
                throw new BizException(ResultCode.SERVER_ERROR, "转写任务创建失败，请稍后再试");
            }
            taskStore.putTask(taskId, itemId);
            log.info("ASR 任务创建: taskId={}, itemId={}, userId={}", taskId, itemId, userId);
            return taskId;
        } catch (TencentCloudSDKException e) {
            log.error("ASR 创建任务失败 itemId={}", itemId, e);
            if (e.getErrorCode() != null && e.getErrorCode().contains("LimitExceeded")) {
                throw new BizException(ResultCode.PARAM_ERROR, "转写额度已达上限，请明日再试");
            }
            throw new BizException(ResultCode.SERVER_ERROR, "转写任务创建失败，请稍后再试");
        }
    }

    /** 轮询任务状态；完成时幂等落库 transcript */
    public AsrTaskVO poll(Long userId, Long taskId) {
        Long itemId = taskStore.getTask(taskId);
        if (itemId == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "转写任务不存在或已过期");
        }
        MuseumItemDO item = museumItemDao.selectById(itemId);
        if (item == null) {
            throw new BizException(ResultCode.CONTENT_NOT_FOUND);
        }
        requireActiveMember(userId, item.getFamilyId());

        DescribeTaskStatusRequest req = new DescribeTaskStatusRequest();
        req.setTaskId(taskId);
        try {
            DescribeTaskStatusResponse resp = buildClient(props.getAsr()).DescribeTaskStatus(req);
            TaskStatus data = resp.getData();
            // StatusStr 取值：waiting / doing / success / failed
            String status = data == null || !StringUtils.hasText(data.getStatusStr()) ? "doing" : data.getStatusStr();
            boolean done = "success".equals(status) || "done".equals(status);
            String transcript = null;
            if (done && data.getResult() != null) {
                transcript = extractText(data.getResult());
                if (StringUtils.hasText(transcript) && !StringUtils.hasText(item.getTranscript())) {
                    MuseumItemDO update = new MuseumItemDO();
                    update.setId(item.getId());
                    update.setTranscript(transcript);
                    museumItemDao.updateById(update);
                    log.info("ASR 转写完成并落库: itemId={}, length={}", itemId, transcript.length());
                }
            }
            String result = StringUtils.hasText(item.getTranscript()) ? item.getTranscript() : transcript;
            return new AsrTaskVO(status, result);
        } catch (TencentCloudSDKException e) {
            log.error("ASR 查询任务失败 taskId={}", taskId, e);
            throw new BizException(ResultCode.SERVER_ERROR, "转写状态查询失败，请稍后再试");
        }
    }

    /** Result 兼容两种格式：JSON（含 voice_text_str）或带分段时间戳前缀的纯文本 */
    private String extractText(String result) {
        String text = result;
        try {
            com.fasterxml.jackson.databind.JsonNode node = mapper.readTree(result);
            if (node.isObject() && node.hasNonNull("voice_text_str")) {
                text = node.get("voice_text_str").asText("");
            }
        } catch (Exception ignored) {
            // 非 JSON，按纯文本处理
        }
        if (text == null) {
            return "";
        }
        // 去掉分段时间戳，如 [0:0.020,0:2.380]
        return text.replaceAll("\\[\\d+:\\d+\\.\\d+,\\d+:\\d+\\.\\d+\\]", "").trim();
    }

    private AsrClient buildClient(AiProperties.Asr cfg) {
        Credential cred = new Credential(cfg.getSecretId(), cfg.getSecretKey());
        HttpProfile httpProfile = new HttpProfile();
        httpProfile.setEndpoint("asr.tencentcloudapi.com");
        ClientProfile profile = new ClientProfile(ClientProfile.SIGN_TC3_256, httpProfile);
        return new AsrClient(cred, cfg.getRegion(), profile);
    }

    /** 家族编辑权限：家庭管理员及以上 */
    private void requireEditor(Long userId, Long familyId) {
        FamilyMemberDO member = requireActiveMember(userId, familyId);
        if (!RoleType.fromCode(member.getRole()).allow(RoleType.HOUSEHOLD_ADMIN)) {
            throw new BizException(ResultCode.FORBIDDEN);
        }
    }

    private FamilyMemberDO requireActiveMember(Long userId, Long familyId) {
        FamilyMemberDO member = familyMemberDao.selectOne(new LambdaQueryWrapper<FamilyMemberDO>()
                .eq(FamilyMemberDO::getUserId, userId)
                .eq(FamilyMemberDO::getFamilyId, familyId)
                .eq(FamilyMemberDO::getStatus, 1));
        if (member == null) {
            throw new BizException(ResultCode.NOT_FAMILY_MEMBER);
        }
        return member;
    }
}
