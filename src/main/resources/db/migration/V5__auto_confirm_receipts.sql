-- Сразу добавлять распознанные чеки в расходы (без подтверждения)
alter table app_user add column auto_confirm_receipts boolean default true not null;
