-- 初始化基础数据（幂等，可重复执行）
-- 1 号车型作为“未归类”默认项，供截图归类流程使用
MERGE INTO brand (modelid, modelname, createtime, updatetime, state)
KEY (modelid)
VALUES (1, '未归类', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 1);
