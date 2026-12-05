# Admin API
All admin routes require a Firebase ID token and admin claim or UID allowlist:
- GET /api/admin/users?limit=30&pageToken=...&q=...
- GET /api/admin/users/:uid
- POST /api/admin/users/:uid/disable {disabled:true|false}
- PUT /api/admin/users/:uid/claims {role:"admin|content_manager|support",enabled:true|false}
- DELETE /api/admin/users/:uid (disable + soft-delete marker; does not erase health data)
- GET /api/admin/audit
- POST /api/admin/notifications/topic {topic,title,body}
- GET /api/content?type=dua
- POST /api/content/admin {type,id,payload}
- PATCH /api/content/admin/:id {payload}
- DELETE /api/content/admin/:id
