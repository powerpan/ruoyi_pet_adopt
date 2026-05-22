# 宠物领养平台

这是一个基于 RuoYi + Vue 的课程作业版宠物领养平台。当前重构后只保留“领养主闭环”，去掉社区、商家服务、寄养授权、健康提醒等扩展模块，降低代码和数据库复杂度。

## 当前业务范围

- 用户主页：维护昵称、头像、简介和主页封面。
- 宠物档案：记录用户自己的宠物基础资料。
- 领养大厅：展示已审核通过的待领养宠物，支持按关键词、物种、城市和状态筛选。
- 发布领养：发布方提交待领养宠物资料，等待后台审核。
- 领养申请：申请人提交姓名、电话、居住情况、养宠经验、申请理由和承诺。
- 申请沟通：申请人与发布方围绕看宠安排和领养条件进行站内留言。
- 约看与确认：发布方安排看宠时间地点，双方确认后完成领养。
- 回访处理：领养完成后生成回访记录，提交健康、生活状态和异常说明。
- 通知中心：审核、申请、沟通、确认和回访结果进入站内通知。
- 后台管理：管理用户主页、宠物档案、领养审核、申请处理、回访处理和数据统计。

## 保留数据表

- `pet_user_profile`
- `pet_profile`
- `pet_adoption_pet`
- `pet_adoption_application`
- `pet_adoption_message`
- `pet_adoption_followup`
- `pet_notification`
- `pet_audit_record`

## 已下线模块

- 社区内容：话题、帖子、评论、点赞收藏。
- 商家服务：商家入驻、服务项目、预约咨询、服务消息、服务评价。
- 寄养授权：商家复制宠物档案和寄养关系。
- 健康提醒：健康记录、到期提醒页面和提醒同步任务。
- 博主认证：用户主页只保留基础资料，不再承载认证审核。

## 数据库导入

推荐导入完整演示脚本：

```bash
mysql -h127.0.0.1 -P3306 -uroot -p < sql/ruoyi_pet_adopt.sql
```

如果只需要空业务数据和系统启动数据，导入最小脚本：

```bash
mysql -h127.0.0.1 -P3306 -uroot -p < sql/ruoyi_pet_adopt_minimal.sql
```

如果旧库已经导入过历史版本，可打开 `sql/cleanup_pet_adopt_redundant.sql`，把内容粘贴到 phpMyAdmin 的 SQL 执行窗口。命令行环境也可以执行：

```bash
mysql -h127.0.0.1 -P3306 -uroot -p < sql/cleanup_pet_adopt_redundant.sql
```

默认管理员账号：

- 用户名：`admin`
- 密码：`admin123`

开发环境默认数据库连接：

- 数据库：`ruoyi_pet_adopt`
- 用户名：`root`
- 密码：`root`

如果本机 MySQL 密码不同，修改 [application-dev.yml](/Users/ericpan/game_project/ruoyi_pet_adopt/ruoyi-admin/src/main/resources/application-dev.yml) 中的 `RUOYI_PET_ADOPT_DB_PASSWORD` 默认值，或启动后端时传入同名环境变量。
