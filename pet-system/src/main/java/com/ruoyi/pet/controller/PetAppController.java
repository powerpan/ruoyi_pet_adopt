/*
 * Copyright: https://github.com/powerpan/ruoyi_pet_adopt.git
 */
package com.ruoyi.pet.controller;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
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
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.pet.domain.PetAdoptionApplication;
import com.ruoyi.pet.domain.PetAdoptionFollowup;
import com.ruoyi.pet.domain.PetAdoptionMessage;
import com.ruoyi.pet.domain.PetAdoptionPet;
import com.ruoyi.pet.domain.PetNotification;
import com.ruoyi.pet.domain.PetProfile;
import com.ruoyi.pet.domain.PetUserProfile;
import com.ruoyi.pet.mapper.PetAdoptionApplicationMapper;
import com.ruoyi.pet.mapper.PetAdoptionFollowupMapper;
import com.ruoyi.pet.mapper.PetAdoptionMessageMapper;
import com.ruoyi.pet.mapper.PetAdoptionPetMapper;
import com.ruoyi.pet.mapper.PetNotificationMapper;
import com.ruoyi.pet.mapper.PetProfileMapper;
import com.ruoyi.pet.mapper.PetUserProfileMapper;
import com.ruoyi.pet.service.PetNotificationService;

@RestController
@RequestMapping("/app/pet")
public class PetAppController extends BaseController {
    @Autowired private PetUserProfileMapper userProfileMapper;
    @Autowired private PetProfileMapper petProfileMapper;
    @Autowired private PetNotificationMapper notificationMapper;
    @Autowired private PetAdoptionPetMapper adoptionPetMapper;
    @Autowired private PetAdoptionApplicationMapper adoptionApplicationMapper;
    @Autowired private PetAdoptionMessageMapper adoptionMessageMapper;
    @Autowired private PetAdoptionFollowupMapper adoptionFollowupMapper;
    @Autowired private PetNotificationService notificationService;

    @GetMapping("/profile")
    public R<PetUserProfile> profile() {
        Long userId = SecurityUtils.getUserId();
        PetUserProfile profile = userProfileMapper.selectOne(new QueryWrapper<PetUserProfile>().eq("user_id", userId));
        if (profile == null) {
            profile = new PetUserProfile();
            profile.setUserId(userId);
            profile.setNickname(SecurityUtils.getUsername());
            profile.setAvatar("");
            profile.setBio("");
            profile.setHomepageCover("");
            profile.setCreateBy(SecurityUtils.getUsername());
            profile.setCreateTime(new Date());
            userProfileMapper.insert(profile);
        }
        return R.ok(profile);
    }

    @PutMapping("/profile")
    public R<Integer> updateProfile(@RequestBody PetUserProfile profile) {
        Long userId = SecurityUtils.getUserId();
        PetUserProfile exists = userProfileMapper.selectOne(new QueryWrapper<PetUserProfile>().eq("user_id", userId));
        if (exists == null) {
            profile.setUserId(userId);
            profile.setNickname(StringUtils.isNotEmpty(profile.getNickname()) ? profile.getNickname() : SecurityUtils.getUsername());
            profile.setAvatar(StringUtils.isEmpty(profile.getAvatar()) ? "" : profile.getAvatar());
            profile.setBio(StringUtils.isEmpty(profile.getBio()) ? "" : profile.getBio());
            profile.setHomepageCover(StringUtils.isEmpty(profile.getHomepageCover()) ? "" : profile.getHomepageCover());
            profile.setCreateBy(SecurityUtils.getUsername());
            profile.setCreateTime(new Date());
            return R.ok(userProfileMapper.insert(profile));
        }
        exists.setNickname(profile.getNickname());
        exists.setAvatar(profile.getAvatar());
        exists.setBio(profile.getBio());
        exists.setHomepageCover(profile.getHomepageCover());
        exists.setUpdateBy(SecurityUtils.getUsername());
        exists.setUpdateTime(new Date());
        return R.ok(userProfileMapper.update(exists, new UpdateWrapper<PetUserProfile>().eq("user_id", userId)));
    }

    @GetMapping("/notifications")
    public TableDataInfo notifications(@RequestParam(required = false) Integer status,
                                      @RequestParam(required = false) String noticeType) {
        Long userId = SecurityUtils.getUserId();
        startPage();
        return getDataTable(notificationMapper.selectUserNotifications(userId, status, noticeType));
    }

    @GetMapping("/notifications/unread-count")
    public R<Long> unreadNotificationCount() {
        return R.ok(notificationService.countUnread(SecurityUtils.getUserId()));
    }

    @PutMapping("/notifications/{id:[0-9]+}/read")
    public R<Integer> readNotification(@PathVariable Long id) {
        return R.ok(notificationMapper.update(null, new UpdateWrapper<PetNotification>()
                .eq("id", id)
                .eq("receiver_user_id", SecurityUtils.getUserId())
                .set("status", 1)
                .set("read_time", new Date())
                .set("update_by", SecurityUtils.getUsername())
                .set("update_time", new Date())));
    }

    @PutMapping("/notifications/read-all")
    public R<Integer> readAllNotifications() {
        return R.ok(notificationMapper.update(null, new UpdateWrapper<PetNotification>()
                .eq("receiver_user_id", SecurityUtils.getUserId())
                .eq("status", 0)
                .set("status", 1)
                .set("read_time", new Date())
                .set("update_by", SecurityUtils.getUsername())
                .set("update_time", new Date())));
    }

    @DeleteMapping("/notifications/{ids:[0-9,]+}")
    public R<Integer> deleteNotifications(@PathVariable Long[] ids) {
        return R.ok(notificationMapper.delete(new QueryWrapper<PetNotification>()
                .in("id", Arrays.asList(ids))
                .eq("receiver_user_id", SecurityUtils.getUserId())));
    }

    @GetMapping("/pets")
    public TableDataInfo pets() {
        startPage();
        QueryWrapper<PetProfile> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", SecurityUtils.getUserId()).orderByDesc("create_time");
        return getDataTable(petProfileMapper.selectList(wrapper));
    }

    @PostMapping("/pets")
    public R<Integer> addPet(@RequestBody PetProfile pet) {
        if (pet == null || StringUtils.isEmpty(pet.getName()) || StringUtils.isEmpty(pet.getSpecies())) {
            return R.fail("请填写宠物名称和物种");
        }
        pet.setUserId(SecurityUtils.getUserId());
        pet.setStatus(defaultInt(pet.getStatus(), 0));
        pet.setCreateBy(SecurityUtils.getUsername());
        pet.setCreateTime(new Date());
        return R.ok(petProfileMapper.insert(pet));
    }

    @PutMapping("/pets")
    public R<Integer> updatePet(@RequestBody PetProfile pet) {
        if (pet == null || pet.getId() == null) {
            return R.fail("宠物档案不存在");
        }
        if (StringUtils.isEmpty(pet.getName()) || StringUtils.isEmpty(pet.getSpecies())) {
            return R.fail("请填写宠物名称和物种");
        }
        pet.setUserId(SecurityUtils.getUserId());
        pet.setUpdateBy(SecurityUtils.getUsername());
        pet.setUpdateTime(new Date());
        return R.ok(petProfileMapper.update(pet, new UpdateWrapper<PetProfile>()
                .eq("id", pet.getId())
                .eq("user_id", pet.getUserId())));
    }

    @DeleteMapping("/pets/{ids:[0-9,]+}")
    public R<Integer> deletePets(@PathVariable Long[] ids) {
        return R.ok(petProfileMapper.delete(new QueryWrapper<PetProfile>()
                .in("id", Arrays.asList(ids))
                .eq("user_id", SecurityUtils.getUserId())));
    }

    @Anonymous
    @GetMapping("/adoptions")
    public TableDataInfo adoptionList(@RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) String species,
                                     @RequestParam(required = false) String city,
                                     @RequestParam(required = false) Integer status) {
        startPage();
        return getDataTable(adoptionPetMapper.selectPublicAdoptions(keyword, species, city, status));
    }

    @GetMapping("/adoptions/mine")
    public TableDataInfo myAdoptions(@RequestParam(required = false) Integer status,
                                    @RequestParam(required = false) String keyword) {
        startPage();
        return getDataTable(adoptionPetMapper.selectUserPublished(SecurityUtils.getUserId(), status, keyword));
    }

    @Anonymous
    @GetMapping("/adoptions/{id:[0-9]+}")
    public R<PetAdoptionPet> adoptionDetail(@PathVariable Long id) {
        PetAdoptionPet pet = adoptionPetMapper.selectById(id);
        if (pet == null) {
            return R.fail("待领养宠物不存在");
        }
        Long userId = anonymousUserIdOrNull();
        boolean visible = isPublicAdoptionStatus(pet.getStatus())
                || (userId != null && (userId.equals(pet.getPublisherUserId()) || userId.equals(pet.getAdoptedUserId())));
        if (!visible) {
            return R.fail("待领养宠物不存在或暂未公开");
        }
        return R.ok(pet);
    }

    @PostMapping("/adoptions")
    public R<Long> addAdoption(@RequestBody PetAdoptionPet pet) {
        if (pet == null || StringUtils.isEmpty(pet.getName()) || StringUtils.isEmpty(pet.getSpecies())) {
            return R.fail("请填写宠物名称和物种");
        }
        pet.setPublisherUserId(SecurityUtils.getUserId());
        pet.setStatus(1);
        pet.setAuditReason("");
        pet.setAdoptedUserId(null);
        pet.setAdoptedTime(null);
        pet.setCreateBy(SecurityUtils.getUsername());
        pet.setCreateTime(new Date());
        adoptionPetMapper.insert(pet);
        return R.ok(pet.getId());
    }

    @PutMapping("/adoptions")
    public R<Integer> updateAdoption(@RequestBody PetAdoptionPet pet) {
        if (pet == null || pet.getId() == null) {
            return R.fail("待领养宠物不存在");
        }
        PetAdoptionPet exists = adoptionPetMapper.selectOne(new QueryWrapper<PetAdoptionPet>()
                .eq("id", pet.getId())
                .eq("publisher_user_id", SecurityUtils.getUserId()));
        if (exists == null) {
            return R.fail("待领养宠物不存在或无权编辑");
        }
        if (exists.getStatus() != null && (exists.getStatus() == 2 || exists.getStatus() == 3 || exists.getStatus() == 4)) {
            return R.fail("已公开、已预约或已领养的记录不能直接编辑");
        }
        if (StringUtils.isEmpty(pet.getName()) || StringUtils.isEmpty(pet.getSpecies())) {
            return R.fail("请填写宠物名称和物种");
        }
        pet.setPublisherUserId(SecurityUtils.getUserId());
        pet.setStatus(1);
        pet.setAuditReason("");
        pet.setAdoptedUserId(null);
        pet.setAdoptedTime(null);
        pet.setUpdateBy(SecurityUtils.getUsername());
        pet.setUpdateTime(new Date());
        return R.ok(adoptionPetMapper.update(pet, new UpdateWrapper<PetAdoptionPet>()
                .eq("id", pet.getId())
                .eq("publisher_user_id", SecurityUtils.getUserId())
                .notIn("status", Arrays.asList(2, 3, 4))));
    }

    @DeleteMapping("/adoptions/{ids:[0-9,]+}")
    public R<Integer> deleteAdoptions(@PathVariable Long[] ids) {
        List<Long> idList = Arrays.asList(ids);
        List<Long> deletableIds = adoptionPetMapper.selectObjs(new QueryWrapper<PetAdoptionPet>()
                .select("id")
                .in("id", idList)
                .eq("publisher_user_id", SecurityUtils.getUserId())
                .in("status", Arrays.asList(0, 5, 6)))
                .stream()
                .map(item -> Long.valueOf(String.valueOf(item)))
                .collect(Collectors.toList());
        if (deletableIds.isEmpty()) {
            return R.ok(0);
        }
        long applicationCount = adoptionApplicationMapper.selectCount(new QueryWrapper<PetAdoptionApplication>()
                .in("adoption_pet_id", deletableIds));
        long followupCount = adoptionFollowupMapper.selectCount(new QueryWrapper<PetAdoptionFollowup>()
                .in("adoption_pet_id", deletableIds));
        if (applicationCount > 0 || followupCount > 0) {
            return R.fail("待领养宠物已有申请或回访记录，请改为下架以保留业务历史");
        }
        return R.ok(adoptionPetMapper.delete(new QueryWrapper<PetAdoptionPet>()
                .in("id", deletableIds)));
    }

    @PostMapping("/adoptions/{id:[0-9]+}/applications")
    public R<Long> applyAdoption(@PathVariable Long id, @RequestBody PetAdoptionApplication application) {
        PetAdoptionPet pet = adoptionPetMapper.selectById(id);
        if (pet == null || pet.getStatus() == null || pet.getStatus() != 2) {
            return R.fail("当前宠物暂不可申请领养");
        }
        Long userId = SecurityUtils.getUserId();
        if (userId.equals(pet.getPublisherUserId())) {
            return R.fail("发布方不能申请自己发布的宠物");
        }
        long exists = adoptionApplicationMapper.selectCount(new QueryWrapper<PetAdoptionApplication>()
                .eq("adoption_pet_id", id)
                .eq("applicant_user_id", userId)
                .notIn("status", Arrays.asList(3, 4, 6, 7)));
        if (exists > 0) {
            return R.fail("你已提交过该宠物的领养申请，请勿重复提交");
        }
        if (application == null || StringUtils.isEmpty(application.getRealName()) || StringUtils.isEmpty(application.getPhone())) {
            return R.fail("请填写真实姓名和联系电话");
        }
        application.setAdoptionPetId(id);
        application.setApplicantUserId(userId);
        application.setPublisherUserId(pet.getPublisherUserId());
        application.setStatus(0);
        application.setReviewReason("");
        application.setCreateBy(SecurityUtils.getUsername());
        application.setCreateTime(new Date());
        adoptionApplicationMapper.insert(application);
        notificationService.create(pet.getPublisherUserId(), userId, "adoption_application", "adoption_application",
                application.getId(), "收到新的领养申请", "宠物「" + pet.getName() + "」收到新的领养申请，请及时处理。", "/adoption-manage");
        return R.ok(application.getId());
    }

    @GetMapping("/adoption-applications/mine")
    public TableDataInfo myAdoptionApplications(@RequestParam(required = false) Integer status) {
        startPage();
        return getDataTable(adoptionApplicationMapper.selectUserApplications(SecurityUtils.getUserId(), status));
    }

    @GetMapping("/adoption-applications/received")
    public TableDataInfo receivedAdoptionApplications(@RequestParam(required = false) Integer status,
                                                     @RequestParam(required = false) Long adoptionPetId) {
        startPage();
        return getDataTable(adoptionApplicationMapper.selectReceivedApplications(SecurityUtils.getUserId(), status, adoptionPetId));
    }

    @GetMapping("/adoption-applications/{applicationId}/messages")
    public R<List<PetAdoptionMessage>> adoptionApplicationMessages(@PathVariable String applicationId) {
        Long parsedApplicationId = parseApplicationId(applicationId);
        if (parsedApplicationId == null) {
            return R.fail("申请记录缺少ID，请刷新后重试");
        }
        PetAdoptionApplication application = authorizedAdoptionApplication(parsedApplicationId);
        if (application == null) {
            return R.fail("领养申请不存在或无权查看对话");
        }
        return R.ok(adoptionMessageMapper.selectByApplicationId(parsedApplicationId));
    }

    @PostMapping("/adoption-applications/{applicationId}/messages")
    public R<Integer> addAdoptionApplicationMessage(@PathVariable String applicationId, @RequestBody PetAdoptionMessage message) {
        Long parsedApplicationId = parseApplicationId(applicationId);
        if (parsedApplicationId == null) {
            return R.fail("申请记录缺少ID，请刷新后重试");
        }
        PetAdoptionApplication application = authorizedAdoptionApplication(parsedApplicationId);
        if (application == null) {
            return R.fail("领养申请不存在或无权发送消息");
        }
        if (isTerminalAdoptionApplication(application.getStatus())) {
            return R.fail("已结束的申请不能继续沟通");
        }
        String content = message == null || message.getContent() == null ? "" : message.getContent().trim();
        if (StringUtils.isEmpty(content)) {
            return R.fail("消息内容不能为空");
        }
        String actorRole = adoptionApplicationActorRole(application);
        if (actorRole == null) {
            return R.fail("领养申请不存在或无权发送消息");
        }
        PetAdoptionMessage insert = new PetAdoptionMessage();
        insert.setApplicationId(parsedApplicationId);
        insert.setAdoptionPetId(application.getAdoptionPetId());
        insert.setSenderUserId(SecurityUtils.getUserId());
        insert.setSenderRole(actorRole);
        insert.setMessageType("text");
        insert.setContent(content);
        insert.setCreateBy(SecurityUtils.getUsername());
        insert.setCreateTime(new Date());
        int rows = adoptionMessageMapper.insert(insert);
        notifyAdoptionMessage(application, actorRole, content);
        return R.ok(rows);
    }

    @PutMapping("/adoption-applications/status")
    @Transactional(rollbackFor = Exception.class)
    public R<Integer> updateAdoptionApplicationStatus(@RequestBody PetAdoptionApplication application) {
        if (application == null || application.getId() == null || !isAllowedAdoptionApplicationStatus(application.getStatus())) {
            return R.fail("申请状态不合法");
        }
        PetAdoptionApplication exists = adoptionApplicationMapper.selectById(application.getId());
        if (exists == null || !SecurityUtils.getUserId().equals(exists.getPublisherUserId())) {
            return R.fail("领养申请不存在或无权处理");
        }
        if (isTerminalAdoptionApplication(exists.getStatus())) {
            return R.fail("已结束的申请不能重复处理");
        }
        PetAdoptionPet pet = adoptionPetMapper.selectById(exists.getAdoptionPetId());
        if (pet == null || pet.getStatus() == null || pet.getStatus() == 4) {
            return R.fail("待领养宠物不存在或已完成领养");
        }
        if (!canTransitionAdoptionApplication(exists.getStatus(), application.getStatus())) {
            return R.fail("当前申请状态不能更新为「" + adoptionApplicationStatusText(application.getStatus()) + "」");
        }
        if (application.getStatus() != null && application.getStatus() == 5) {
            if (exists.getStatus() == null || (exists.getStatus() != 1 && exists.getStatus() != 5)) {
                return R.fail("请先进入沟通，再安排看宠");
            }
            if (application.getVisitTime() == null || application.getVisitAddress() == null || application.getVisitAddress().trim().length() == 0) {
                return R.fail("安排看宠必须填写看宠时间和地点");
            }
            long scheduledCount = adoptionApplicationMapper.selectCount(new QueryWrapper<PetAdoptionApplication>()
                    .eq("adoption_pet_id", pet.getId())
                    .ne("id", exists.getId())
                    .eq("status", 5));
            if (scheduledCount > 0) {
                return R.fail("该宠物已有约看中的申请，请先处理原约看安排");
            }
            if (pet.getStatus() != null && pet.getStatus() != 2 && pet.getStatus() != 3) {
                return R.fail("当前宠物状态不能安排看宠预约");
            }
        }

        PetAdoptionApplication update = new PetAdoptionApplication();
        update.setId(exists.getId());
        update.setStatus(application.getStatus());
        update.setReviewReason(application.getReviewReason());
        update.setVisitTime(application.getVisitTime());
        update.setVisitAddress(application.getVisitAddress());
        update.setUpdateBy(SecurityUtils.getUsername());
        update.setUpdateTime(new Date());

        int rows = adoptionApplicationMapper.update(update, new UpdateWrapper<PetAdoptionApplication>()
                .eq("id", exists.getId())
                .eq("publisher_user_id", SecurityUtils.getUserId())
                .eq("status", exists.getStatus()));
        if (rows == 0) {
            return R.fail("申请状态已变化，请刷新后重试");
        }
        if (application.getStatus() != null && application.getStatus() == 5) {
            int petRows = adoptionPetMapper.update(null, new UpdateWrapper<PetAdoptionPet>()
                    .eq("id", pet.getId())
                    .in("status", Arrays.asList(2, 3))
                    .set("status", 3)
                    .set("update_by", SecurityUtils.getUsername())
                    .set("update_time", new Date()));
            if (petRows == 0) {
                throw new RuntimeException("宠物状态已变化，请刷新后重试");
            }
        } else if (exists.getStatus() != null && exists.getStatus() == 5) {
            adoptionApplicationMapper.update(null, new UpdateWrapper<PetAdoptionApplication>()
                    .eq("id", exists.getId())
                    .eq("status", application.getStatus())
                    .set("visit_time", null)
                    .set("visit_address", ""));
            refreshAdoptionReservationState(pet.getId());
        }

        notificationService.create(exists.getApplicantUserId(), SecurityUtils.getUserId(), "adoption_application_status",
                "adoption_application", exists.getId(), adoptionApplicationStatusTitle(application.getStatus()),
                defaultReviewReason(application.getReviewReason(), "宠物「" + pet.getName() + "」的领养申请状态已更新。"), "/adoption-manage");
        return R.ok(rows);
    }

    @PutMapping("/adoption-applications")
    public R<Integer> updateMyAdoptionApplication(@RequestBody PetAdoptionApplication application) {
        if (application == null || application.getId() == null) {
            return R.fail("领养申请不存在");
        }
        PetAdoptionApplication exists = adoptionApplicationMapper.selectById(application.getId());
        Long userId = SecurityUtils.getUserId();
        if (exists == null || !userId.equals(exists.getApplicantUserId())) {
            return R.fail("领养申请不存在或无权修改");
        }
        if (exists.getStatus() == null || (exists.getStatus() != 0 && exists.getStatus() != 2)) {
            return R.fail("当前申请状态不能补充资料");
        }
        if (StringUtils.isEmpty(application.getRealName()) || StringUtils.isEmpty(application.getPhone())) {
            return R.fail("请填写真实姓名和联系电话");
        }
        PetAdoptionPet pet = adoptionPetMapper.selectById(exists.getAdoptionPetId());
        if (pet == null || pet.getStatus() == null || pet.getStatus() == 4) {
            return R.fail("待领养宠物不存在或已完成领养");
        }
        PetAdoptionApplication update = new PetAdoptionApplication();
        update.setId(exists.getId());
        update.setRealName(application.getRealName());
        update.setPhone(application.getPhone());
        update.setCity(application.getCity());
        update.setHousingType(application.getHousingType());
        update.setPetExperience(application.getPetExperience());
        update.setApplyReason(application.getApplyReason());
        update.setCommitment(application.getCommitment());
        update.setStatus(0);
        update.setReviewReason("");
        update.setUpdateBy(SecurityUtils.getUsername());
        update.setUpdateTime(new Date());

        int rows = adoptionApplicationMapper.update(update, new UpdateWrapper<PetAdoptionApplication>()
                .eq("id", exists.getId())
                .eq("applicant_user_id", userId)
                .in("status", Arrays.asList(0, 2)));
        if (rows > 0) {
            notificationService.create(exists.getPublisherUserId(), userId, "adoption_application_update", "adoption_application",
                    exists.getId(), "领养申请已补充资料", "宠物「" + pet.getName() + "」的领养申请已补充资料，请重新处理。", "/adoption-manage");
        }
        return R.ok(rows);
    }

    @PostMapping("/adoption-applications/{id:[0-9]+}/withdraw")
    @Transactional(rollbackFor = Exception.class)
    public R<Integer> withdrawAdoptionApplication(@PathVariable Long id) {
        PetAdoptionApplication exists = adoptionApplicationMapper.selectById(id);
        Long userId = SecurityUtils.getUserId();
        if (exists == null || !userId.equals(exists.getApplicantUserId())) {
            return R.fail("领养申请不存在或无权撤回");
        }
        if (isTerminalAdoptionApplication(exists.getStatus())) {
            return R.fail("已结束的申请不能撤回");
        }
        Date now = new Date();
        int rows = adoptionApplicationMapper.update(null, new UpdateWrapper<PetAdoptionApplication>()
                .eq("id", exists.getId())
                .eq("applicant_user_id", userId)
                .eq("status", exists.getStatus())
                .set("status", 4)
                .set("visit_time", null)
                .set("visit_address", "")
                .set("review_reason", "申请人主动撤回")
                .set("update_by", SecurityUtils.getUsername())
                .set("update_time", now));
        if (rows == 0) {
            return R.fail("申请状态已变化，请刷新后重试");
        }
        if (exists.getStatus() != null && exists.getStatus() == 5) {
            refreshAdoptionReservationState(exists.getAdoptionPetId());
        }
        PetAdoptionPet pet = adoptionPetMapper.selectById(exists.getAdoptionPetId());
        notificationService.create(exists.getPublisherUserId(), userId, "adoption_application_withdraw", "adoption_application",
                exists.getId(), "领养申请已撤回",
                pet == null ? "有一条领养申请已由申请人撤回。" : "宠物「" + pet.getName() + "」的一条领养申请已由申请人撤回。", "/adoption-manage");
        return R.ok(rows);
    }

    @PostMapping("/adoption-applications/{id:[0-9]+}/confirm")
    @Transactional(rollbackFor = Exception.class)
    public R<Integer> confirmAdoption(@PathVariable Long id) {
        PetAdoptionApplication application = adoptionApplicationMapper.selectById(id);
        if (application == null || !SecurityUtils.getUserId().equals(application.getPublisherUserId())) {
            return R.fail("领养申请不存在或无权确认");
        }
        if (application.getStatus() == null || application.getStatus() != 5) {
            return R.fail("只有已约看宠的申请可以确认移交");
        }
        PetAdoptionPet pet = adoptionPetMapper.selectById(application.getAdoptionPetId());
        if (pet == null || pet.getStatus() == null || pet.getStatus() == 4) {
            return R.fail("待领养宠物不存在或已完成领养");
        }

        Date now = new Date();
        int rows = adoptionApplicationMapper.update(null, new UpdateWrapper<PetAdoptionApplication>()
                .eq("id", id)
                .eq("status", 5)
                .set("status", 6)
                .set("update_by", SecurityUtils.getUsername())
                .set("update_time", now));
        if (rows == 0) {
            return R.fail("申请状态已变化，请刷新后重试");
        }

        int petRows = adoptionPetMapper.update(null, new UpdateWrapper<PetAdoptionPet>()
                .eq("id", pet.getId())
                .in("status", Arrays.asList(2, 3))
                .set("status", 4)
                .set("adopted_user_id", application.getApplicantUserId())
                .set("adopted_time", now)
                .set("update_by", SecurityUtils.getUsername())
                .set("update_time", now));
        if (petRows == 0) {
            throw new RuntimeException("宠物状态已变化，请刷新后重试");
        }

        List<PetAdoptionApplication> autoClosedApplications = adoptionApplicationMapper.selectList(new QueryWrapper<PetAdoptionApplication>()
                .eq("adoption_pet_id", pet.getId())
                .ne("id", id)
                .notIn("status", Arrays.asList(3, 4, 6, 7)));
        adoptionApplicationMapper.update(null, new UpdateWrapper<PetAdoptionApplication>()
                .eq("adoption_pet_id", pet.getId())
                .ne("id", id)
                .notIn("status", Arrays.asList(3, 4, 6, 7))
                .set("status", 7)
                .set("review_reason", "该宠物已完成领养，其他申请自动关闭")
                .set("update_by", SecurityUtils.getUsername())
                .set("update_time", now));
        for (PetAdoptionApplication closed : autoClosedApplications) {
            notificationService.create(closed.getApplicantUserId(), SecurityUtils.getUserId(), "adoption_application_status",
                    "adoption_application", closed.getId(), "领养申请已关闭", "宠物「" + pet.getName() + "」已完成领养，你的申请已自动关闭。", "/adoption-manage");
        }

        createProfileFromAdoption(pet, application.getApplicantUserId());
        createAdoptionFollowupPlans(application, pet, now);
        notificationService.create(application.getApplicantUserId(), SecurityUtils.getUserId(), "adoption_confirmed",
                "adoption_application", application.getId(), "领养移交已确认", "你已成功领养宠物「" + pet.getName() + "」，后续请按回访计划提交照护情况。", "/adoption-manage");
        return R.ok(rows);
    }

    @GetMapping("/adoption-followups")
    public TableDataInfo adoptionFollowups(@RequestParam(required = false) Integer status) {
        startPage();
        return getDataTable(adoptionFollowupMapper.selectUserFollowups(SecurityUtils.getUserId(), status));
    }

    @PostMapping("/adoption-followups/{id:[0-9]+}/submit")
    public R<Integer> submitAdoptionFollowup(@PathVariable Long id, @RequestBody PetAdoptionFollowup followup) {
        PetAdoptionFollowup exists = adoptionFollowupMapper.selectById(id);
        Long userId = SecurityUtils.getUserId();
        if (exists == null || (!userId.equals(exists.getAdopterUserId()) && !userId.equals(exists.getPublisherUserId()))) {
            return R.fail("回访记录不存在或无权提交");
        }
        if (exists.getStatus() != null && (exists.getStatus() == 2 || exists.getStatus() == 4)) {
            return R.fail("已归档或已关闭的回访不能重复提交");
        }
        PetAdoptionFollowup update = new PetAdoptionFollowup();
        update.setId(id);
        update.setActualTime(new Date());
        update.setHealthStatus(followup.getHealthStatus());
        update.setLivingStatus(followup.getLivingStatus());
        update.setImageUrls(followup.getImageUrls());
        update.setAbnormalReason(followup.getAbnormalReason());
        update.setStatus(StringUtils.isEmpty(followup.getAbnormalReason()) ? 2 : 3);
        update.setUpdateBy(SecurityUtils.getUsername());
        update.setUpdateTime(new Date());
        int rows = adoptionFollowupMapper.updateById(update);
        if (update.getStatus() == 3) {
            Long receiver = userId.equals(exists.getAdopterUserId()) ? exists.getPublisherUserId() : exists.getAdopterUserId();
            notificationService.create(receiver, userId, "adoption_followup_abnormal", "adoption_followup",
                    id, "领养回访存在异常", "宠物回访记录已标记异常，请等待平台处理。", "/adoption-manage");
        }
        return R.ok(rows);
    }

    private boolean isPublicAdoptionStatus(Integer status) {
        return status != null && (status == 2 || status == 3 || status == 4);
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
                    .set("update_by", SecurityUtils.getUsername())
                    .set("update_time", new Date()));
        }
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

    private boolean isTerminalAdoptionApplication(Integer status) {
        return status != null && (status == 3 || status == 4 || status == 6 || status == 7);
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

    private String defaultReviewReason(String reason, String fallback) {
        return StringUtils.isEmpty(reason) ? fallback : reason;
    }

    private void createProfileFromAdoption(PetAdoptionPet adoptionPet, Long adopterUserId) {
        PetProfile pet = new PetProfile();
        pet.setUserId(adopterUserId);
        pet.setName(adoptionPet.getName());
        pet.setSpecies(adoptionPet.getSpecies());
        pet.setBreed(adoptionPet.getBreed());
        pet.setGender(adoptionPet.getGender());
        pet.setAvatar(adoptionPet.getCoverUrl());
        pet.setHealthStatus(adoptionPet.getHealthStatus());
        pet.setNeutered(defaultInt(adoptionPet.getNeutered(), 0));
        pet.setStatus(0);
        pet.setCreateBy("adoption");
        pet.setCreateTime(new Date());
        petProfileMapper.insert(pet);
    }

    private void createAdoptionFollowupPlans(PetAdoptionApplication application, PetAdoptionPet pet, Date baseTime) {
        int[] days = new int[] {7, 30, 90};
        for (int i = 0; i < days.length; i++) {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(baseTime);
            calendar.add(Calendar.DAY_OF_MONTH, days[i]);
            PetAdoptionFollowup followup = new PetAdoptionFollowup();
            followup.setApplicationId(application.getId());
            followup.setAdoptionPetId(pet.getId());
            followup.setAdopterUserId(application.getApplicantUserId());
            followup.setPublisherUserId(application.getPublisherUserId());
            followup.setFollowupRound(i + 1);
            followup.setPlanTime(calendar.getTime());
            followup.setStatus(0);
            followup.setCreateBy("adoption");
            followup.setCreateTime(new Date());
            adoptionFollowupMapper.insert(followup);
        }
    }

    private Long anonymousUserIdOrNull() {
        try {
            return SecurityUtils.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer defaultInt(Integer value, Integer fallback) {
        return value == null ? fallback : value;
    }

    private PetAdoptionApplication authorizedAdoptionApplication(Long applicationId) {
        if (applicationId == null) {
            return null;
        }
        PetAdoptionApplication application = adoptionApplicationMapper.selectById(applicationId);
        if (application == null) {
            return null;
        }
        Long userId = SecurityUtils.getUserId();
        if (userId.equals(application.getApplicantUserId()) || userId.equals(application.getPublisherUserId())) {
            return application;
        }
        return null;
    }

    private Long parseApplicationId(String applicationId) {
        if (StringUtils.isEmpty(applicationId) || !applicationId.matches("\\d+")) {
            return null;
        }
        try {
            return Long.valueOf(applicationId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String adoptionApplicationActorRole(PetAdoptionApplication application) {
        Long userId = SecurityUtils.getUserId();
        if (userId.equals(application.getApplicantUserId())) {
            return "applicant";
        }
        if (userId.equals(application.getPublisherUserId())) {
            return "publisher";
        }
        return null;
    }

    private void notifyAdoptionMessage(PetAdoptionApplication application, String actorRole, String content) {
        Long receiverUserId = null;
        if ("applicant".equals(actorRole)) {
            receiverUserId = application.getPublisherUserId();
        } else if ("publisher".equals(actorRole)) {
            receiverUserId = application.getApplicantUserId();
        }
        if (receiverUserId == null || receiverUserId.equals(SecurityUtils.getUserId())) {
            return;
        }
        String snippet = StringUtils.substring(content == null ? "" : content, 0, 80);
        notificationService.create(receiverUserId, SecurityUtils.getUserId(), "adoption_message", "adoption_application",
                application.getId(), "领养沟通有新消息", snippet, "/adoption-manage");
    }
}
