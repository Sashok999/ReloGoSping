ALTER TABLE order_notes ADD COLUMN author VARCHAR(150);
UPDATE order_notes SET author=COALESCE((SELECT name FROM user_accounts u WHERE u.id=order_notes.author_id),'Система');
ALTER TABLE order_notes ALTER COLUMN author SET NOT NULL;
ALTER TABLE order_notes DROP COLUMN author_id;
DROP TABLE refresh_sessions;
DROP TABLE user_roles;
DROP TABLE user_accounts;
