ALTER TABLE accounts ADD COLUMN IF NOT EXISTS account_no varchar(32);
ALTER TABLE accounts ADD COLUMN IF NOT EXISTS currency   varchar(8) DEFAULT 'TRY';
ALTER TABLE accounts ADD COLUMN IF NOT EXISTS active     boolean     DEFAULT true;

UPDATE accounts SET currency='TRY' WHERE currency IS NULL;
UPDATE accounts SET active=true     WHERE active   IS NULL;

UPDATE accounts
SET account_no = CONCAT('ACC-', LPAD((abs(random())*1e12)::bigint::text, 12, '0'))
WHERE account_no IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uk_accounts_account_no ON accounts(account_no);