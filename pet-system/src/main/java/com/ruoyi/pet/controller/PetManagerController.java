/*
 * Copyright: https://github.com/powerpan/ruoyi_pet_adopt.git
 */
package com.ruoyi.pet.controller;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.pet.domain.PetAdoptionApplication;
import com.ruoyi.pet.domain.PetAdoptionFollowup;
import com.ruoyi.pet.domain.PetAdoptionPet;
import com.ruoyi.pet.domain.PetAuditRecord;
import com.ruoyi.pet.domain.PetProfile;
import com.ruoyi.pet.domain.PetUserProfile;
import com.ruoyi.pet.mapper.PetAdoptionApplicationMapper;
import com.ruoyi.pet.mapper.PetAdoptionFollowupMapper;
import com.ruoyi.pet.mapper.PetAdoptionPetMapper;
import com.ruoyi.pet.mapper.PetAuditRecordMapper;
import com.ruoyi.pet.mapper.PetProfileMapper;
import com.ruoyi.pet.mapper.PetUserProfileMapper;
import com.ruoyi.pet.service.PetNotificationService;

@RestController
@RequestMapping("/manager/pet")
public class PetManagerController extends BaseController {
    @Autowired private PetUserProfileMapper userProfileMapper;
    @Autowired private PetProfileMapper petProfileMapper;
    @Autowired private PetAdoptionPetMapper adoptionPetMapper;
    @Autowired private PetAdoptionApplicationMapper adoptionApplicationMapper;
    @Autowired private PetAdoptionFollowupMapper adoptionFollowupMapper;
    @Autowired private PetAuditRecordMapper auditRecordMapper;
    @Autowired private PetNotificationService notificationService;

    @PreAuthorize("@ss.hasPermi('manager:pet:profile:list')")
    @GetMapping("/profiles/list")
    public TableDataInfo profileList(PetUserProfile profile, @RequestParam(required = false) String keyword) {
        startPage();
        QueryWrapper<PetUserProfile> wrapper = new QueryWrapper<>();
        if (profile != null && profile.getUserId() != null) {
            wrapper.eq("user_id", profile.getUserId());
        }
        if (profile != null && StringUtils.isNotEmpty(profile.getNickname())) {
            wrapper.like("nickname", profile.getNickname());
        }
        if (StringUtils.isNotEmpty(keyword)) {
            wrapper.like("nickname", keyword);
        }
        wrapper.orderByDesc("create_time");
        return getDataTable(userProfileMapper.selectList(wrapper));
    }

    @PreAuthorize("@ss.hasPermi('manager:pet:profile:edit')")
    @PutMapping("/profiles")
    public AjaxResult updateProfile(@RequestBody PetUserProfile profile) {
        if (profile == null || profile.getUserId() == null) {
            return error("用户ID不能为空");
        }
        PetUserProfile exists = userProfileMapper.selectOne(new QueryWrapper<PetUserProfile>().eq("user_id", profile.getUserId()));
        if (exists == null) {
            return error("用户主页不存在");
        }
        exists.setNickname(profile.getNickname() == null ? exists.getNickname() : profile.getNickname());
        exists.setAvatar(profile.getAvatar() == null ? exists.getAvatar() : profile.getAvatar());
        exists.setBio(profile.getBio() == null ? exists.getBio() : profile.getBio());
        exists.setHomepageCover(profile.getHomepageCover() == null ? exists.getHomepageCover() : profile.getHomepageCover());
        exists.setUpdateBy(getUsername());
        exists.setUpdateTime(new Date());
        return toAjax(userProfileMapper.updateById(exists));
    }

    @PreAuthorize("@ss.hasPermi('manager:pet:pet:list')")
    @GetMapping("/pets/list")
    public TableDataInfo petList(PetProfile pet) {
        startPage();
        return getDataTable(petProfileMapper.selectManagerPets(pet == null ? null : pet.getUserId(), pet == null ? null : pet.getName()));
    }

    @PreAuthorize("@ss.hasPermi('manager:pet:adoption:list')")
    @GetMapping("/adoptions/list")
    public TableDataInfo adoptionList(PetAdoptionPet pet, @RequestParam(required = false) String statusScope,
                                      @RequestParam(required = false) String keyword) {
        startPage();
        String search = StringUtils.isNotEmpty(keyword) ? keyword : (pet == null ? null : pet.getName());
        return getDataTable(adoptionPetMapper.selectManagerAdoptions(pet == null ? null : pet.getStatus(), statusScope, search));
    }

    @PreAuthorize("@ss.hasPermi('manager:pet:adoption:review')")
    @Log(title = "待领养宠物审核", businessType = BusinessType.UPDATE)
    @PostMapping("/adoptions/audit")
    @Transactional(rollbackFor = Exception.class)
    public AjaxResult auditAdoption(@RequestBody PetAuditRecord audit) {
        if (!isAllowedAuditStatus(audit.getAuditStatus(), 2, 6)) {
            return error("审核状态不合法");
        }
        if (audit.getTargetId() == null) {
            return error("审核目标不能为空");
        }
        PetAdoptionPet pet = adoptionPetMapper.selectById(audit.getTargetId());
        int updated = adoptionPetMapper.update(null, new UpdateWrapper<PetAdoptionPet>()
                .eq("id", audit.getTargetId()).eq("status", 1)
                .set("status", audit.getAuditStatus())
                .set("audit_reason", defaultText(audit.getAuditReason(), ""))
                .set("update_by", getUsername())
                .set("update_time", new Date()));
        if (updated == 0) {
            return error("仅待审核领养宠物可处理，已处理记录请在审核历史中查看");
        }
        saveAudit("adoption_pet", audit);
        if (pet != null) {
            boolean passed = audit.getAuditStatus() == 2;
            notificationService.create(pet.getPublisherUserId(), SecurityUtils.getUserId(), "adoption_audit", "adoption_pet",
                    pet.getId(), passed ? "待领养宠物审核通过" : "待领养宠物审核未通过",
                    passed ? "宠物「" + pet.getName() + "」已进入领养大厅。" : defaultText(audit.getAuditReason(), "宠物「" + pet.getName() + "」未通过审核。"),
                    passed ? "/adoptions/" + pet.getId() : "/adoption-manage");
        }
        return success();
    }

    @PreAuthorize("@ss.hasPermi('manager:pet:adoption:review')")
    @PutMapping("/adoptions/status")
    public AjaxResult updateAdoptionStatus(@RequestBody PetAdoptionPet pet) {
        if (pet == null || pet.getId() == null || pet.getStatus() == null || (pet.getStatus() != 2 && pet.getStatus() != 5)) {
            return error("领养宠物状态不合法");
        }
        PetAdoptionPet exists = adoptionPetMapper.selectById(pet.getId());
        if (exists == null) {
            return error("待领养宠物不存在");
        }
        if (pet.getStatus() == 5 && (exists.getStatus() == null || (exists.getStatus() != 2 && exists.getStatus() != 3))) {
            return error("只有已发布或已预约的领养宠物可以下架");
        }
        if (pet.getStatus() == 2 && (exists.getStatus() == null || exists.getStatus() != 5)) {
            return error("只有已下架的领养宠物可以恢复展示");
        }

        Integer nextStatus = pet.getStatus();
        if (nextStatus == 2 && hasScheduledAdoptionApplication(exists.getId())) {
            nextStatus = 3;
        }
        int rows = adoptionPetMapper.update(null, new UpdateWrapper<PetAdoptionPet>()
                .eq("id", pet.getId())
                .eq("status", exists.getStatus())
                .set("status", nextStatus)
                .set("audit_reason", defaultText(pet.getAuditReason(), exists.getAuditReason()))
                .set("update_by", getUsername())
                .set("update_time", new Date()));
        if (rows == 0) {
            return error("待领养宠物状态已变化，请刷新后重试");
        }
        if (nextStatus == 3 && exists.getStatus() != 3) {
            notificationService.create(exists.getPublisherUserId(), SecurityUtils.getUserId(), "adoption_status", "adoption_pet",
                    exists.getId(), "待领养宠物已安排看宠", "宠物「" + exists.getName() + "」进入预约中。", "/adoption-manage");
        }
        return toAjax(rows);
    }

    @PreAuthorize("@ss.hasPermi('manager:pet:adoptionApplication:list')")
    @GetMapping("/adoption-applications/list")
    public TableDataInfo adoptionApplicationList(PetAdoptionApplication application, @RequestParam(required = false) String keyword) {
        startPage();
        String search = StringUtils.isNotEmpty(keyword) ? keyword : (application == null ? null : application.getRealName());
        return getDataTable(adoptionApplicationMapper.selectManagerApplications(application == null ? null : application.getStatus(), search));
    }

    @PreAuthorize("@ss.hasPermi('manager:pet:adoptionApplication:list')")
    @PutMapping("/adoption-applications/status")
    @Transactional(rollbackFor = Exception.class)
    public AjaxResult updateAdoptionApplicationStatus(@RequestBody PetAdoptionApplication application) {
        if (application == null || application.getId() == null || !isAllowedAdoptionApplicationStatus(application.getStatus())) {
            return error("申请状态不合法");
        }
        PetAdoptionApplication exists = adoptionApplicationMapper.selectById(application.getId());
        if (exists == null) {
            return error("领养申请不存在");
        }
        if (isTerminalAdoptionApplication(exists.getStatus())) {
            return error("已结束的申请不能重复处理");
        }
        PetAdoptionPet pet = adoptionPetMapper.selectById(exists.getAdoptionPetId());
        if (pet == null || pet.getStatus() == null || pet.getStatus() == 4) {
            return error("待领养宠物不存在或已完成领养");
        }
        if (!canTransitionAdoptionApplication(exists.getStatus(), application.getStatus())) {
            return error("当前申请状态不能更新为\"" + adoptionApplicationStatusText(application.getStatus()) + "\"");
        }
        if (application.getStatus() != null && application.getStatus() == 5) {
            if (exists.getStatus() == null || (exists.getStatus() != 1 && exists.getStatus() != 5)) {
                return error("请先进入沟通，再安排看宠");
            }
            if (application.getVisitTime() == null || StringUtils.isEmpty(application.getVisitAddress())) {
                return error("安排看宠必须填写看宠时间和地点");
            }
            long scheduledCount = adoptionApplicationMapper.selectCount(new QueryWrapper<PetAdoptionApplication>()
                    .eq("adoption_pet_id", pet.getId())
                    .ne("id", exists.getId())
                    .eq("status", 5));
            if (scheduledCount > 0) {
                return error("该宠物已有约看中的申请，请先处理原约看安排");
            }
            if (pet.getStatus() != null && pet.getStatus() != 2 && pet.getStatus() != 3) {
                return error("当前宠物状态不能安排看宠预约");
            }
        }

        PetAdoptionApplication update = new PetAdoptionApplication();
        update.setId(exists.getId());
        update.setStatus(application.getStatus());
        update.setReviewReason(application.getReviewReason());
        update.setVisitTime(application.getVisitTime());
        update.setVisitAddress(application.getVisitAddress());
        update.setUpdateBy(getUsername());
        update.setUpdateTime(new Date());

        int rows = adoptionApplicationMapper.update(update, new UpdateWrapper<PetAdoptionApplication>()
                .eq("id", exists.getId())
                .eq("status", exists.getStatus()));
        if (rows == 0) {
            return error("申请状态已变化，请刷新后重试");
        }

        if (application.getStatus() != null && application.getStatus() == 5) {
            int petRows = adoptionPetMapper.update(null, new UpdateWrapper<PetAdoptionPet>()
                    .eq("id", pet.getId())
                    .in("status", Arrays.asList(2, 3))
                    .set("status", 3)
                    .set("update_by", getUsername())
                    .set("update_time", new Date()));
            if (petRows == 0) {
                throw new ServiceException("宠物状态已变化，请刷新后重试");
            }
        } else if (exists.getStatus() != null && exists.getStatus() == 5) {
            adoptionApplicationMapper.update(null, new UpdateWrapper<PetAdoptionApplication>()
                    .eq("id", exists.getId())
                    .eq("status", application.getStatus())
                    .set("visit_time", null)
                    .set("visit_address", ""));
            refreshAdoptionReservationState(pet.getId());
        }

        notificationService.create(exists.getApplicantUserId(), SecurityUtils.getUserId(), "adoption_application_status", "adoption_application",
                exists.getId(), adoptionApplicationStatusTitle(application.getStatus()),
                defaultText(application.getReviewReason(), "你的领养申请已由平台更新状态。"), "/adoption-manage");
        return toAjax(rows);
    }

    @PreAuthorize("@ss.hasPermi('manager:pet:adoptionFollowup:list')")
    @GetMapping("/adoption-followups/list")
    public TableDataInfo adoptionFollowupList(PetAdoptionFollowup followup, @RequestParam(required = false) String keyword) {
        startPage();
        return getDataTable(adoptionFollowupMapper.selectManagerFollowups(followup == null ? null : followup.getStatus(), keyword));
    }

    @PreAuthorize("@ss.hasPermi('manager:pet:adoptionFollowup:list')")
    @PutMapping("/adoption-followups/handle")
    public AjaxResult handleAdoptionFollowup(@RequestBody PetAdoptionFollowup followup) {
        if (followup == null || followup.getId() == null || !isAllowedAdoptionFollowupHandleStatus(followup.getStatus())) {
            return error("回访处理状态不合法");
        }
        PetAdoptionFollowup exists = adoptionFollowupMapper.selectById(followup.getId());
        if (exists == null) {
            return error("回访记录不存在");
        }
        if (exists.getStatus() == null || exists.getStatus() == 2 || exists.getStatus() == 4) {
            return error(exists.getStatus() == null ? "回访状态异常，请刷新后重试" : "已归档或已关闭的回访不能重复处理");
        }
        int rows = adoptionFollowupMapper.update(null, new UpdateWrapper<PetAdoptionFollowup>()
                .eq("id", followup.getId())
                .eq("status", exists.getStatus())
                .set("status", followup.getStatus())
                .set("handle_result", followup.getHandleResult())
                .set("update_by", getUsername())
                .set("update_time", new Date()));
        if (rows == 0) {
            return error("回访状态已变化，请刷新后重试");
        }

        String handleText = adoptionFollowupHandleTitle(followup.getStatus());
        String msg = StringUtils.isEmpty(followup.getHandleResult())
                ? (followup.getStatus() == 4 ? "你的领养回访记录有更新。" : "你的领养回访记录有最新处理结果。")
                : followup.getHandleResult();
        notificationService.create(exists.getAdopterUserId(), SecurityUtils.getUserId(), "adoption_followup_handle", "adoption_followup",
                exists.getId(), handleText, msg, "/adoption-manage");
        if (!exists.getPublisherUserId().equals(exists.getAdopterUserId())) {
            notificationService.create(exists.getPublisherUserId(), SecurityUtils.getUserId(), "adoption_followup_handle", "adoption_followup",
                exists.getId(), handleText, msg, "/adoption-manage");
        }
        return toAjax(rows);
    }

    @PreAuthorize("@ss.hasPermi('manager:pet:statistics:view')")
    @GetMapping("/statistics/overview")
    public AjaxResult statisticsOverview() {
        Map<String, Object> data = new HashMap<>(16);
        data.put("profiles", userProfileMapper.selectCount(new QueryWrapper<PetUserProfile>()));
        data.put("pets", adoptionPetMapper.selectCount(new QueryWrapper<PetAdoptionPet>()));
        data.put("adoptions", adoptionPetMapper.selectCount(new QueryWrapper<PetAdoptionPet>().in("status", Arrays.asList(2, 3, 4, 5))));
        data.put("pendingAdoptions", adoptionPetMapper.selectCount(new QueryWrapper<PetAdoptionPet>().eq("status", 1)));
        data.put("successfulAdoptions", adoptionPetMapper.selectCount(new QueryWrapper<PetAdoptionPet>().eq("status", 4)));
        data.put("applications", adoptionApplicationMapper.selectCount(new QueryWrapper<PetAdoptionApplication>()));
        data.put("pendingApplications", adoptionApplicationMapper.selectCount(new QueryWrapper<PetAdoptionApplication>().eq("status", 0)));
        data.put("followups", adoptionFollowupMapper.selectCount(new QueryWrapper<PetAdoptionFollowup>()));
        data.put("pendingAdoptionFollowups", adoptionFollowupMapper.selectCount(new QueryWrapper<PetAdoptionFollowup>().eq("status", 0)));
        data.put("abnormalAdoptionFollowups", adoptionFollowupMapper.selectCount(new QueryWrapper<PetAdoptionFollowup>().eq("status", 3)));
        return AjaxResult.success(data);
    }

    @PreAuthorize("@ss.hasPermi('manager:pet:statistics:view')")
    @GetMapping("/statistics/adoption")
    public AjaxResult statisticsAdoption() {
        Map<String, Object> data = new HashMap<>(8);
        data.put("adoptions", adoptionPetMapper.selectCount(new QueryWrapper<PetAdoptionPet>().in("status", Arrays.asList(2, 3, 4, 5))));
        data.put("pendingAdoptions", adoptionPetMapper.selectCount(new QueryWrapper<PetAdoptionPet>().eq("status", 1)));
        data.put("publishedAdoptions", adoptionPetMapper.selectCount(new QueryWrapper<PetAdoptionPet>().eq("status", 2)));
        data.put("reservedAdoptions", adoptionPetMapper.selectCount(new QueryWrapper<PetAdoptionPet>().eq("status", 3)));
        data.put("successfulAdoptions", adoptionPetMapper.selectCount(new QueryWrapper<PetAdoptionPet>().eq("status", 4)));
        return AjaxResult.success(data);
    }

    private boolean isAllowedAdoptionApplicationStatus(Integer status) {
        return status != null && (status == 1 || status == 2 || status == 3 || status == 5 || status == 7);
    }

    private boolean canTransitionAdoptionApplication(Integer currentStatus, Integer nextStatus) {
        if (currentStatus == null || nextStatus == null || isTerminalAdoptionApplication(currentStatus)) {
            return false;
        }
        if (nextStatus == 1) {
            return currentStatus == 0 || currentStatus == 5;
        }
        if (nextStatus == 2) {
            return currentStatus == 0 || currentStatus == 1;
        }
        if (nextStatus == 3) {
            return currentStatus == 0 || currentStatus == 1 || currentStatus == 2 || currentStatus == 5;
        }
        if (nextStatus == 5) {
            return currentStatus == 1 || currentStatus == 5;
        }
        if (nextStatus == 7) {
            return currentStatus == 1 || currentStatus == 2 || currentStatus == 5;
        }
        return false;
    }

    private boolean isAllowedAdoptionFollowupHandleStatus(Integer status) {
        return status != null && (status == 2 || status == 4);
    }

    private boolean hasScheduledAdoptionApplication(Long adoptionPetId) {
        return adoptionApplicationMapper.selectCount(new QueryWrapper<PetAdoptionApplication>()
                .eq("adoption_pet_id", adoptionPetId)
                .eq("status", 5)) > 0;
    }

    private boolean isTerminalAdoptionApplication(Integer status) {
        return status != null && (status == 3 || status == 4 || status == 6 || status == 7);
    }

    private void refreshAdoptionReservationState(Long adoptionPetId) {
        if (adoptionPetId == null) {
            return;
        }
        long scheduledCount = adoptionApplicationMapper.selectCount(new QueryWrapper<PetAdoptionApplication>()
                .eq("adoption_pet_id", adoptionPetId)
                .eq("status", 5));
        if (scheduledCount == 0) {
            adoptionPetMapper.update(null, new UpdateWrapper<PetAdoptionPet>()
                    .eq("id", adoptionPetId)
                    .eq("status", 3)
                    .set("status", 2)
                    .set("update_by", getUsername())
                    .set("update_time", new Date()));
        }
    }

    private String adoptionApplicationStatusTitle(Integer status) {
        if (status != null && status == 1) {
            return "领养申请已进入沟通";
        }
        if (status != null && status == 2) {
            return "领养申请需要补充资料";
        }
        if (status != null && status == 3) {
            return "领养申请未通过";
        }
        if (status != null && status == 5) {
            return "已安排看宠";
        }
        if (status != null && status == 7) {
            return "领养申请已关闭";
        }
        return "领养申请状态已更新";
    }

    private String adoptionApplicationStatusText(Integer status) {
        if (status != null && status == 1) {
            return "沟通中";
        }
        if (status != null && status == 2) {
            return "待补充";
        }
        if (status != null && status == 3) {
            return "拒绝";
        }
        if (status != null && status == 5) {
            return "已约看宠";
        }
        if (status != null && status == 7) {
            return "已关闭";
        }
        return "未知";
    }

    private String adoptionFollowupHandleTitle(Integer status) {
        if (status != null && status == 2) {
            return "回访已正常归档";
        }
        if (status != null && status == 4) {
            return "回访已关闭";
        }
        return "回访状态已更新";
    }

    private boolean isAllowedAuditStatus(Integer auditStatus, int passStatus, int rejectStatus) {
        return auditStatus != null && (auditStatus == passStatus || auditStatus == rejectStatus);
    }

    private void saveAudit(String targetType, PetAuditRecord audit) {
        audit.setTargetType(targetType);
        audit.setAuditorId(SecurityUtils.getUserId());
        audit.setCreateBy(getUsername());
        audit.setCreateTime(new Date());
        auditRecordMapper.insert(audit);
    }

    private String defaultText(String value, String fallback) {
        return StringUtils.isEmpty(value) ? fallback : value;
    }
}
