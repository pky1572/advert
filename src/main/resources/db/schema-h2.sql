-- H2 (MODE=MySQL) 建表脚本，幂等，可重复启动
-- 由 mysql.sql 转换而来，去除了 MySQL 专有的 ENGINE / CHARSET / COMMENT / USING BTREE 语法

CREATE TABLE IF NOT EXISTS brand
(
    modelid    INT NOT NULL AUTO_INCREMENT,
    modelname  VARCHAR(255) DEFAULT NULL,
    createtime TIMESTAMP    DEFAULT NULL,
    updatetime TIMESTAMP    DEFAULT NULL,
    state      INT          DEFAULT 1,
    PRIMARY KEY (modelid)
);

CREATE TABLE IF NOT EXISTS picture
(
    pictreid    INT NOT NULL AUTO_INCREMENT,
    websiteid   INT          DEFAULT NULL,
    websiteurl  VARCHAR(255) DEFAULT NULL,
    websitename VARCHAR(255) DEFAULT NULL,
    articleurl  VARCHAR(255) DEFAULT NULL,
    title       VARCHAR(255) DEFAULT NULL,
    pictreurl   VARCHAR(255) DEFAULT NULL,
    modelname   VARCHAR(64)  DEFAULT NULL,
    level       VARCHAR(64)  DEFAULT NULL,
    createtime  TIMESTAMP    DEFAULT NULL,
    updatetime  TIMESTAMP    DEFAULT NULL,
    state       INT          DEFAULT 1,
    PRIMARY KEY (pictreid)
);

CREATE TABLE IF NOT EXISTS position
(
    locationid INT NOT NULL AUTO_INCREMENT,
    websiteid  INT          DEFAULT NULL,
    region     VARCHAR(2000) DEFAULT NULL,
    scrollarea VARCHAR(2000) DEFAULT NULL,
    level      VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (locationid)
);

CREATE TABLE IF NOT EXISTS reptile
(
    reptileid  INT NOT NULL AUTO_INCREMENT,
    locationid INT          DEFAULT NULL,
    websiteid  INT          DEFAULT NULL,
    divtitle   VARCHAR(2000) DEFAULT NULL,
    PRIMARY KEY (reptileid)
);

CREATE TABLE IF NOT EXISTS role
(
    roleid     INT NOT NULL AUTO_INCREMENT,
    modelid    INT          DEFAULT NULL,
    modelname  VARCHAR(255) DEFAULT NULL,
    roletitle  VARCHAR(255) DEFAULT NULL,
    websiteid  INT          DEFAULT NULL,
    websiteurl VARCHAR(255) DEFAULT NULL,
    createtime TIMESTAMP    DEFAULT NULL,
    updatetime TIMESTAMP    DEFAULT NULL,
    state      INT          DEFAULT 1,
    PRIMARY KEY (roleid)
);

CREATE TABLE IF NOT EXISTS website
(
    websiteid   INT NOT NULL AUTO_INCREMENT,
    websitename VARCHAR(64) NOT NULL,
    websiteurl  VARCHAR(255) NOT NULL,
    createtime  TIMESTAMP   DEFAULT NULL,
    updatetime  TIMESTAMP   DEFAULT NULL,
    state       INT         DEFAULT 1,
    PRIMARY KEY (websiteid)
);

-- 兼容已存在的数据库：XPath 可能超过 255 字符，启动时扩展字段长度（重复执行安全）
ALTER TABLE position ALTER COLUMN region VARCHAR(2000);
ALTER TABLE position ALTER COLUMN scrollarea VARCHAR(2000);
ALTER TABLE reptile ALTER COLUMN divtitle VARCHAR(2000);
