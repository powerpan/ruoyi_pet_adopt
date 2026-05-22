package com.ruoyi.pet.service;

import java.util.Date;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.pet.domain.PetNotification;
import com.ruoyi.pet.mapper.PetNotificationMapper;

@Service
public class PetNotificationService {
    @Autowired private PetNotificationMapper notificationMapper;

    public void create(Long receiverUserId, Long actorUserId, String noticeType, String targetType,
                       Long targetId, String title, String content, String actionUrl) {
        if (receiverUserId == null || StringUtils.isEmpty(title)) {
            return;
        }
        PetNotification notification = new PetNotification();
        notification.setReceiverUserId(receiverUserId);
        notification.setActorUserId(actorUserId);
        notification.setNoticeType(defaultText(noticeType, "system"));
        notification.setTargetType(defaultText(targetType, "general"));
        notification.setTargetId(targetId);
        notification.setTitle(title);
        notification.setContent(content == null ? "" : content);
        notification.setActionUrl(actionUrl == null ? "" : actionUrl);
        notification.setStatus(0);
        notification.setCreateBy(actorUserId == null ? "system" : String.valueOf(actorUserId));
        notification.setCreateTime(new Date());
        notificationMapper.insert(notification);
    }

    public long countUnread(Long receiverUserId) {
        return notificationMapper.countUnread(receiverUserId);
    }

    private String defaultText(String value, String fallback) {
        return StringUtils.isEmpty(value) ? fallback : value;
    }
}
