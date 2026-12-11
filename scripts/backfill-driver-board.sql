-- 一次性回填：给尚未设置驱动板标识的 IO 统一标记为 raspberrypi。
-- 在 Pi 上首次部署本版本前，针对实际 SQLite 库手工执行一次：
--   sqlite3 <path-to-homeset_db.db> < scripts/backfill-driver-board.sql
UPDATE pi_io SET driver_board = 'raspberrypi' WHERE driver_board IS NULL;
