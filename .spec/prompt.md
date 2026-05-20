# User CSV Export — RuoYi Classic CR Test Case

Target repository: **yangzongzhuan/RuoYi** (RuoYi 经典单体版，非 RuoYi-Vue).

Implement a new admin API to export the system user list as CSV, following existing RuoYi patterns:

- Controller in `ruoyi-admin` module
- Service / mapper in corresponding `ruoyi-system` packages
- Reuse `SysUser` domain types

## API sketch

- `GET /system/user/export` (or path consistent with existing `SysUserController` routes)
- Query params: `userName` (optional), `status` (optional)
- Response: `text/csv` with `Content-Disposition: attachment; filename="users.csv"`

Defects in `case.yaml` are **intentional** for code review evaluation.
