-- 启动阶段单实例运行，先清空再重建
DELETE FROM io_use_view;@@

-- switch do/di
INSERT OR REPLACE INTO io_use_view(io_id, device_id)
SELECT s.do, d.id
FROM device d
JOIN switch s ON s.id = d.switch_id
WHERE d.deleted = 0 AND s.deleted = 0 AND s.do IS NOT NULL;@@

INSERT OR REPLACE INTO io_use_view(io_id, device_id)
SELECT s.di, d.id
FROM device d
JOIN switch s ON s.id = d.switch_id
WHERE d.deleted = 0 AND s.deleted = 0 AND s.di IS NOT NULL;@@

-- 串口 GPIO（所属设备已软删除时不写入）
INSERT OR REPLACE INTO io_use_view(io_id, device_id)
SELECT pil.io_id, owner.device_id
FROM pi_io_list pil
JOIN serial_device sd ON sd.id = pil.serial_device_id
LEFT JOIN (
    SELECT si.serial_id, MIN(si.device_id) AS device_id
    FROM serial_ids si
    GROUP BY si.serial_id
) owner ON owner.serial_id = pil.serial_device_id
LEFT JOIN device d ON d.id = owner.device_id
WHERE sd.deleted = 0
  AND (owner.device_id IS NULL OR d.deleted = 0);@@
