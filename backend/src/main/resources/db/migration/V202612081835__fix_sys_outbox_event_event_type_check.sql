-- database.md V1.5 4.51（设计澄清 CR-T-007）：ck_sys_outbox_event_event_type 补 product.violation_lifted、shop.unfrozen，
-- 与 5.19 的 22 个事件类型一致。只重建该 CHECK，不改表结构；基线迁移不修改。
ALTER TABLE sys_outbox_event
  DROP CHECK ck_sys_outbox_event_event_type,
  ADD CONSTRAINT ck_sys_outbox_event_event_type CHECK (event_type IN (
    'order.paid','order.timeout_cancelled','order.shipped','order.confirmed','order.auto_confirmed','order.pay_reminder',
    'aftersale.created','aftersale.status_changed','aftersale.deadline_reminder','aftersale.return_shipped',
    'refund.requested','return_back.returned','cs.leave_message.created','cs.merchant_replied',
    'archive.reviewed','application.reviewed','product.violation_off','shop.frozen',
    'product.violation_lifted','shop.unfrozen','settlement.settled','kb.chunks.created'));
