package com.family.heritage.controller;

import com.family.heritage.common.Result;
import com.family.heritage.common.RoleType;
import com.family.heritage.dto.CommentSaveDTO;
import com.family.heritage.dto.LikeToggleDTO;
import com.family.heritage.security.SecurityUtils;
import com.family.heritage.security.annotation.FamilyRole;
import com.family.heritage.service.InteractionService;
import com.family.heritage.vo.CommentVO;
import com.family.heritage.vo.LikeBatchVO;
import com.family.heritage.vo.LikeStateVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "内容互动")
@RestController
@RequestMapping("/v1/families/{familyId}")
@RequiredArgsConstructor
public class InteractionController {

    private final InteractionService interactionService;

    @Operation(summary = "评论列表（根评论 + 楼中楼回复预览）")
    @GetMapping("/comments")
    @FamilyRole(RoleType.MEMBER)
    public Result<List<CommentVO>> listComments(@PathVariable("familyId") Long familyId,
                                                @RequestParam("targetType") String targetType,
                                                @RequestParam("targetId") Long targetId) {
        return Result.ok(interactionService.listComments(familyId, targetType, targetId));
    }

    @Operation(summary = "楼中楼回复列表（某根评论下的全部回复）")
    @GetMapping("/comments/{commentId}/replies")
    @FamilyRole(RoleType.MEMBER)
    public Result<List<CommentVO>> listReplies(@PathVariable("familyId") Long familyId,
                                               @PathVariable("commentId") Long commentId) {
        return Result.ok(interactionService.listReplies(familyId, commentId));
    }

    @Operation(summary = "发布评论")
    @PostMapping("/comments")
    @FamilyRole(RoleType.MEMBER)
    public Result<CommentVO> addComment(@PathVariable("familyId") Long familyId,
                                        @Valid @RequestBody CommentSaveDTO dto) {
        return Result.ok(interactionService.addComment(familyId, dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "删除评论（本人或家族管理员）")
    @DeleteMapping("/comments/{commentId}")
    @FamilyRole(RoleType.MEMBER)
    public Result<Void> deleteComment(@PathVariable("familyId") Long familyId,
                                      @PathVariable("commentId") Long commentId) {
        interactionService.deleteComment(familyId, commentId, SecurityUtils.getUserId());
        return Result.ok();
    }

    @Operation(summary = "点赞/取消点赞（切换）")
    @PostMapping("/likes/toggle")
    @FamilyRole(RoleType.MEMBER)
    public Result<LikeStateVO> toggleLike(@PathVariable("familyId") Long familyId,
                                          @Valid @RequestBody LikeToggleDTO dto) {
        return Result.ok(interactionService.toggleLike(familyId, dto, SecurityUtils.getUserId()));
    }

    @Operation(summary = "单个目标点赞状态")
    @GetMapping("/likes")
    @FamilyRole(RoleType.MEMBER)
    public Result<LikeStateVO> likeState(@PathVariable("familyId") Long familyId,
                                         @RequestParam("targetType") String targetType,
                                         @RequestParam("targetId") Long targetId) {
        return Result.ok(interactionService.likeState(familyId, targetType, targetId, SecurityUtils.getUserId()));
    }

    @Operation(summary = "批量点赞状态（列表页徽标，targetIds 逗号分隔）")
    @GetMapping("/likes/batch")
    @FamilyRole(RoleType.MEMBER)
    public Result<List<LikeBatchVO>> batchLikeState(@PathVariable("familyId") Long familyId,
                                                    @RequestParam("targetType") String targetType,
                                                    @RequestParam("targetIds") List<Long> targetIds) {
        return Result.ok(interactionService.batchLikeState(familyId, targetType, targetIds, SecurityUtils.getUserId()));
    }
}
