package com.family.heritage.service;

import com.family.heritage.common.PageResult;
import com.family.heritage.dto.BindPersonDTO;
import com.family.heritage.dto.CreateFamilyDTO;
import com.family.heritage.dto.JoinApplyDTO;
import com.family.heritage.dto.UpdateFamilyDTO;
import com.family.heritage.vo.FamilyInviteVO;
import com.family.heritage.vo.FamilyMemberVO;
import com.family.heritage.vo.FamilySimpleVO;
import com.family.heritage.vo.FamilyVO;
import com.family.heritage.vo.JoinRequestVO;
import com.family.heritage.vo.MyBindingVO;
import com.family.heritage.vo.PendingCountVO;
import com.family.heritage.vo.MyRoleVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 家族服务：建族 / 家族资料 / 邀请码 / 入族申请审核 / 成员管理 / 绑定谱系人物
 */
public interface FamilyService {

    FamilyVO create(CreateFamilyDTO dto, Long userId);

    FamilyVO getDetail(Long familyId, Long userId);

    void update(Long familyId, UpdateFamilyDTO dto);

    /**
     * 更新辈分字配置（家族管理员），后端归一化为逗号分隔；空表示清空。
     * generationBase 为列表第 1 条对应的基准世代，可为 null（按第 1 世起算）。
     */
    void updateGenerationChars(Long familyId, String generationChars, Integer generationBase);

    /**
     * 上传/更换家族封面（家族管理员），返回封面访问地址
     */
    String updateCover(Long familyId, MultipartFile file);

    String resetInviteCode(Long familyId);

    List<FamilySimpleVO> listMine(Long userId);

    MyRoleVO getMyRole(Long familyId, Long userId);

    PageResult<FamilyMemberVO> getMembers(Long familyId, long pageNo, long pageSize);

    FamilyInviteVO getByInviteCode(String inviteCode);

    void applyJoin(Long familyId, JoinApplyDTO dto, Long userId);

    PageResult<JoinRequestVO> listJoinRequests(Long familyId, String status, long pageNo, long pageSize);

    /**
     * 我的入族申请记录（个人中心）
     */
    PageResult<JoinRequestVO> listMyJoinRequests(Long userId, long pageNo, long pageSize);

    void reviewJoin(Long familyId, Long requestId, String action, String comment, Long reviewerId);

    void bindPerson(Long familyId, BindPersonDTO dto, Long userId);

    /** 我绑定的谱系人物（未绑定时返回 null） */
    MyBindingVO getMyBinding(Long familyId, Long userId);

    /** 解除谱系人物绑定 */
    void unbindPerson(Long familyId, Long userId);

    void removeMember(Long familyId, Long targetUserId);

    /**
     * 转让家族管理员（仅现任家族管理员可操作）：
     * 原管理员降为普通成员，目标成员升为家族管理员，family.creator_id 同步更新。
     * 创建者退出/长期不活跃时由此接口交接管理权，避免家族管理僵死。
     */
    void transferAdmin(Long familyId, Long operatorId, Long targetUserId);

    /**
     * 解散家族（家族管理员）：删除家族全部数据（家族树、绑定关系、分支、博物馆、
     * 时间轴、家族史、公告、留言、提案、入族申请）及 COS 中 Family/{familyId}/ 全部文件
     */
    void dissolve(Long familyId);

    /**
     * 审核中心待审数量聚合（家族管理员角标）：入族申请 / 时间轴投稿 / 藏品投稿 / 编辑提案
     */
    PendingCountVO pendingCount(Long familyId);
}
