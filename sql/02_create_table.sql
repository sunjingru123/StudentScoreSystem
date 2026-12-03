-- ==========================================
-- 综合测评管理系统数据库初始化脚本【修复版】
-- PostgreSQL
-- ==========================================

-- ==========================================
-- 用户表
-- ==========================================
CREATE TABLE IF NOT EXISTS sys_user
(
    id              BIGSERIAL PRIMARY KEY,
    student_no      VARCHAR(20) UNIQUE NOT NULL,
    username        VARCHAR(50) UNIQUE NOT NULL,
    password        VARCHAR(255) NOT NULL,
    real_name       VARCHAR(50) NOT NULL,
    gender          SMALLINT,
    phone           VARCHAR(20),
    email           VARCHAR(100),
    class_name      VARCHAR(100),
    status          SMALLINT DEFAULT 1,
    create_time     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- sys_department系统部门表
-- ==========================================
CREATE TABLE IF NOT EXISTS sys_department
(
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    code            VARCHAR(50) UNIQUE,
    description     VARCHAR(255),
    status          SMALLINT DEFAULT 1,
    create_time     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 岗位表
-- ==========================================
CREATE TABLE IF NOT EXISTS sys_position
(
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(50) NOT NULL,
    description     VARCHAR(255),
    status          SMALLINT DEFAULT 1,
    create_time     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 用户岗位关联表
-- ==========================================
CREATE TABLE IF NOT EXISTS sys_user_position
(
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    department_id   BIGINT NOT NULL,
    position_id     BIGINT NOT NULL,
    create_time     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_user
        FOREIGN KEY(user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_department
        FOREIGN KEY(department_id) REFERENCES sys_department(id),
    CONSTRAINT fk_position
        FOREIGN KEY(position_id) REFERENCES sys_position(id)
);

-- ==========================================
-- 学期表
-- ==========================================
CREATE TABLE IF NOT EXISTS sys_semester
(
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    start_date      DATE,
    end_date        DATE,
    status          INTEGER DEFAULT 1,
    description     TEXT,
    create_time     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 活动模板表
-- ==========================================
CREATE TABLE IF NOT EXISTS activity_template
(
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 活动表
-- ==========================================
CREATE TABLE IF NOT EXISTS activity
(
    id BIGSERIAL PRIMARY KEY,
    template_id BIGINT,
    name VARCHAR(100) NOT NULL,
    location VARCHAR(255),
    start_time TIMESTAMP,
    end_time TIMESTAMP,
    organizer_id BIGINT,
    status SMALLINT DEFAULT 1,
    description TEXT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_activity_template
        FOREIGN KEY(template_id) REFERENCES activity_template(id),
    CONSTRAINT fk_activity_organizer
        FOREIGN KEY(organizer_id) REFERENCES sys_user(id)
);

-- ==========================================
-- 活动学生关联表
-- ==========================================
CREATE TABLE IF NOT EXISTS activity_student
(
    id BIGSERIAL PRIMARY KEY,
    activity_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    join_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status SMALLINT DEFAULT 1,
    score NUMERIC(10,2),

    CONSTRAINT fk_activity_student_activity
        FOREIGN KEY(activity_id) REFERENCES activity(id),
    CONSTRAINT fk_activity_student_user
        FOREIGN KEY(student_id) REFERENCES sys_user(id)
);

-- ==========================================
-- 活动档案表
-- ==========================================
CREATE TABLE IF NOT EXISTS activity_archive
(
    id BIGSERIAL PRIMARY KEY,
    activity_id BIGINT NOT NULL,
    file_name VARCHAR(255),
    file_path VARCHAR(500),
    file_type VARCHAR(50),
    uploader_id BIGINT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_archive_activity
        FOREIGN KEY(activity_id) REFERENCES activity(id),
    CONSTRAINT fk_archive_user
        FOREIGN KEY(uploader_id) REFERENCES sys_user(id)
);

-- ==========================================
-- 测评加分规则表【新建表自带department_id】
-- ==========================================
CREATE TABLE IF NOT EXISTS score_rule
(
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    score_type SMALLINT,
    score NUMERIC(10,2) NOT NULL,
    department_id BIGINT,
    description TEXT,
    status SMALLINT DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 加分申请单表
-- ==========================================
CREATE TABLE IF NOT EXISTS score_apply
(
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL,
    activity_id BIGINT,
    rule_id BIGINT NOT NULL,
    apply_score NUMERIC(10,2),
    material_file VARCHAR(500),
    description TEXT,
    status SMALLINT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_apply_student
        FOREIGN KEY(student_id) REFERENCES sys_user(id),
    CONSTRAINT fk_apply_activity
        FOREIGN KEY(activity_id) REFERENCES activity(id),
    CONSTRAINT fk_apply_rule
        FOREIGN KEY(rule_id) REFERENCES score_rule(id)
);

-- ==========================================
-- 加分审核表
-- ==========================================
CREATE TABLE IF NOT EXISTS score_audit
(
    id BIGSERIAL PRIMARY KEY,
    apply_id BIGINT NOT NULL,
    auditor_id BIGINT,
    audit_status SMALLINT DEFAULT 0,
    audit_comment TEXT,
    audit_time TIMESTAMP,

    CONSTRAINT fk_audit_apply
        FOREIGN KEY(apply_id) REFERENCES score_apply(id),
    CONSTRAINT fk_audit_user
        FOREIGN KEY(auditor_id) REFERENCES sys_user(id)
);

-- ==========================================
-- 加分记录表
-- ==========================================
CREATE TABLE IF NOT EXISTS score_record
(
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL,
    rule_id BIGINT NOT NULL,
    score NUMERIC(10,2) NOT NULL,
    semester_id BIGINT,
    source_type VARCHAR(50),
    source_id BIGINT,
    admin_hidden SMALLINT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_record_student
        FOREIGN KEY(student_id) REFERENCES sys_user(id),
    CONSTRAINT fk_record_rule
        FOREIGN KEY(rule_id) REFERENCES score_rule(id),
    CONSTRAINT fk_record_semester
        FOREIGN KEY(semester_id) REFERENCES sys_semester(id)
);

-- ==========================================
-- 加分修改日志表
-- ==========================================
CREATE TABLE IF NOT EXISTS score_modify_log
(
    id BIGSERIAL PRIMARY KEY,
    record_id BIGINT NOT NULL,
    old_score NUMERIC(10,2),
    new_score NUMERIC(10,2),
    modifier_id BIGINT,
    reason TEXT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_modify_record
        FOREIGN KEY(record_id) REFERENCES score_record(id),
    CONSTRAINT fk_modify_user
        FOREIGN KEY(modifier_id) REFERENCES sys_user(id)
);

-- ==========================================
-- 加分流水表
-- ==========================================
CREATE TABLE IF NOT EXISTS score_flow
(
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL,
    change_score NUMERIC(10,2),
    before_score NUMERIC(10,2),
    after_score NUMERIC(10,2),
    change_type VARCHAR(50),
    description TEXT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_flow_student
        FOREIGN KEY(student_id) REFERENCES sys_user(id)
);

-- ==========================================
-- 文件表
-- ==========================================
CREATE TABLE IF NOT EXISTS file_info
(
    id BIGSERIAL PRIMARY KEY,
    file_name VARCHAR(255) NOT NULL,
    file_type VARCHAR(50),
    file_size BIGINT,
    file_path VARCHAR(500),
    uploader_id BIGINT,
    business_type VARCHAR(50),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_file_user
        FOREIGN KEY(uploader_id) REFERENCES sys_user(id)
);

-- ==========================================
-- 通知消息
-- ==========================================
CREATE TABLE IF NOT EXISTS notice_message
(
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    content TEXT,
    sender_id BIGINT,
    receiver_id BIGINT,
    read_status INTEGER DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_notice_sender
        FOREIGN KEY(sender_id) REFERENCES sys_user(id),
    CONSTRAINT fk_notice_receiver
        FOREIGN KEY(receiver_id) REFERENCES sys_user(id)
);

-- ==========================================
-- 系统公告
-- ==========================================
CREATE TABLE IF NOT EXISTS system_notice
(
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    content TEXT,
    publisher_id BIGINT,
    status INTEGER DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_system_notice_user
        FOREIGN KEY(publisher_id) REFERENCES sys_user(id)
);

-- ==========================================
-- 操作日志
-- ==========================================
CREATE TABLE IF NOT EXISTS operation_log
(
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT,
    operation VARCHAR(200),
    method VARCHAR(200),
    request_url VARCHAR(500),
    ip VARCHAR(50),
    description TEXT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_operation_user
        FOREIGN KEY(user_id) REFERENCES sys_user(id)
);

-- ==========================================
-- 课程信息
-- ==========================================
CREATE TABLE IF NOT EXISTS course
(
    id BIGSERIAL PRIMARY KEY,
    course_name VARCHAR(100) NOT NULL,
    teacher_id BIGINT,
    credit INT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 成绩录入
-- ==========================================
CREATE TABLE IF NOT EXISTS score
(
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    score INTEGER,
    semester VARCHAR(50),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 分数调整表 score_admin_adjustment
-- ==========================================
CREATE SEQUENCE IF NOT EXISTS "public"."score_admin_adjustment_id_seq";
CREATE TABLE IF NOT EXISTS "public"."score_admin_adjustment" (
    "id" bigint NOT NULL DEFAULT nextval('public.score_admin_adjustment_id_seq'::regclass),
    "student_id" bigint NOT NULL,
    "admin_id" bigint NOT NULL,
    "adjust_type" smallint NOT NULL,
    "score" numeric(10,2) NOT NULL,
    "reason" varchar(500),
    "create_time" timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY ("id"),
    CONSTRAINT "fk_adjust_student" FOREIGN KEY ("student_id") REFERENCES "public"."sys_user" ("id"),
    CONSTRAINT "fk_adjust_admin" FOREIGN KEY ("admin_id") REFERENCES "public"."sys_user" ("id")
);
ALTER SEQUENCE "public"."score_admin_adjustment_id_seq" OWNED BY "public"."score_admin_adjustment"."id";

-- ==========================================
-- score_record_admin_log
-- ==========================================
CREATE TABLE IF NOT EXISTS score_record_admin_log (
    id BIGSERIAL PRIMARY KEY,
    score_record_id BIGINT NOT NULL,
    admin_id BIGINT NOT NULL,
    operation VARCHAR(50) NOT NULL,
    reason VARCHAR(500),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_score_record_admin_log_record
        FOREIGN KEY (score_record_id) REFERENCES score_record(id),
    CONSTRAINT fk_score_record_admin_log_admin
        FOREIGN KEY (admin_id) REFERENCES sys_user(id)
);

-- ==========================================
-- score_record_operation_log
-- ==========================================
CREATE SEQUENCE IF NOT EXISTS score_record_operation_log_id_seq;
CREATE TABLE IF NOT EXISTS score_record_operation_log (
    id bigint NOT NULL DEFAULT nextval('score_record_operation_log_id_seq'::regclass),
    score_record_id bigint NOT NULL,
    operator_id bigint NOT NULL,
    operation varchar(50) NOT NULL,
    reason varchar(500),
    create_time timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_score_record_operation_record
        FOREIGN KEY (score_record_id) REFERENCES score_record(id),
    CONSTRAINT fk_score_record_operation_operator
        FOREIGN KEY (operator_id) REFERENCES sys_user(id)
);

-- =========================================================
-- 1. 部门表 department 新增 department_type 字段
-- =========================================================
CREATE TABLE IF NOT EXISTS public.department (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    name VARCHAR(100) NOT NULL,
    teacher_id BIGINT NULL,
    department_type SMALLINT NOT NULL DEFAULT 1,
    status SMALLINT NOT NULL DEFAULT 1,
    create_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_department PRIMARY KEY (id),
    CONSTRAINT uk_department_name UNIQUE (name),
    CONSTRAINT ck_department_status CHECK (status IN (0, 1))
);

-- 兼容已存在表，追加字段，重复执行安全
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema='public' AND table_name='department' AND column_name='department_type') THEN
        ALTER TABLE public.department ADD COLUMN department_type SMALLINT NOT NULL DEFAULT 1;
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_department_teacher') THEN
        ALTER TABLE public.department ADD CONSTRAINT fk_department_teacher FOREIGN KEY (teacher_id) REFERENCES public.sys_user(id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_department_teacher_id ON public.department(teacher_id);
CREATE INDEX IF NOT EXISTS idx_department_status ON public.department(status);
CREATE INDEX IF NOT EXISTS idx_department_type ON public.department(department_type);

-- =========================================================
-- 1.1 组织层级（部门 / 大社团 / 小社团）
--
-- department_type：
--   1 = 部门
--   2 = 大社团
--   3 = 小社团（隶属于某个大社团）
--
-- parent_id：
--   仅小社团使用，指向所属大社团的 department.id；
--   部门与大社团为 NULL。
--
-- 只新增列/索引与约束，不修改、不删除任何已有组织数据。
-- =========================================================
ALTER TABLE public.department
    ADD COLUMN IF NOT EXISTS parent_id BIGINT NULL;

CREATE INDEX IF NOT EXISTS idx_department_parent_id
    ON public.department(parent_id);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_department_type'
    ) THEN
        ALTER TABLE public.department
            ADD CONSTRAINT ck_department_type
            CHECK (department_type IN (1, 2, 3));
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_department_parent'
    ) THEN
        ALTER TABLE public.department
            ADD CONSTRAINT fk_department_parent
            FOREIGN KEY (parent_id) REFERENCES public.department(id);
    END IF;
END $$;

-- =========================================================
-- 2. 用户部门关联 sys_user_department
-- =========================================================
CREATE TABLE IF NOT EXISTS public.sys_user_department (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    position VARCHAR(30) NOT NULL DEFAULT '干事',
    status SMALLINT NOT NULL DEFAULT 1,
    join_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_sys_user_department PRIMARY KEY (id),
    CONSTRAINT uk_sys_user_department UNIQUE (user_id, department_id),
    CONSTRAINT ck_sys_user_department_status CHECK (status IN (0, 1)),
    CONSTRAINT ck_sys_user_department_position CHECK (position IN ('干事','副部长','部长'))
);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_user_department_user') THEN
        ALTER TABLE public.sys_user_department ADD CONSTRAINT fk_user_department_user FOREIGN KEY (user_id) REFERENCES public.sys_user(id);
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_user_department_department') THEN
        ALTER TABLE public.sys_user_department ADD CONSTRAINT fk_user_department_department FOREIGN KEY (department_id) REFERENCES public.department(id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_user_department_user_id ON public.sys_user_department(user_id);
CREATE INDEX IF NOT EXISTS idx_user_department_dept_id ON public.sys_user_department(department_id);
CREATE INDEX IF NOT EXISTS idx_user_department_position ON public.sys_user_department(position);
CREATE INDEX IF NOT EXISTS idx_user_department_status ON public.sys_user_department(status);

-- =========================================================
-- 2.1 成员职位层级 position_level
--
-- position       ：组织内真实职位名称（部长 / 站长 / 理事长 / 主任 …）
-- position_level ：归一后的系统权限层级（干事 / 副部长 / 部长）
--
-- 系统权限一律按 position_level 判断，
-- 因此站长与部长、副站长与副部长权限完全一致，
-- 但界面上仍然保留原始职位名称。
--
-- 同时放开 position 的旧 CHECK 约束（只允许干事/副部长/部长），
-- 以便保存 站长、理事长、主任 等真实职位名称。
-- =========================================================
ALTER TABLE public.sys_user_department
    ADD COLUMN IF NOT EXISTS position_level VARCHAR(20) NOT NULL DEFAULT '干事';

UPDATE public.sys_user_department
SET position_level = CASE
        WHEN position IN ('部长', '站长', '理事长', '主席', '主任')
            THEN '部长'
        WHEN position IN ('副部长', '副站长', '副理事长', '副主席', '副主任')
            THEN '副部长'
        ELSE '干事'
    END
WHERE position_level IS NULL
   OR position_level NOT IN ('干事', '副部长', '部长');

ALTER TABLE public.sys_user_department
    DROP CONSTRAINT IF EXISTS ck_sys_user_department_position;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_sys_user_department_level'
    ) THEN
        ALTER TABLE public.sys_user_department
            ADD CONSTRAINT ck_sys_user_department_level
            CHECK (position_level IN ('干事', '副部长', '部长'));
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_user_department_level
    ON public.sys_user_department(position_level);

-- =========================================================
-- 2.2 系统岗位增加 level 字段
--
-- sys_position.name  ：岗位显示名称（部长 / 站长 / 理事长 …）
-- sys_position.level ：该岗位对应的系统权限层级
--
-- RoleInterceptor 同时匹配 name 与 level，
-- 于是「站长」自动拥有「部长」的全部系统权限。
-- =========================================================
ALTER TABLE public.sys_position
    ADD COLUMN IF NOT EXISTS level VARCHAR(20);

UPDATE public.sys_position
SET level = name
WHERE level IS NULL OR level = '';

-- 新增组织职位对应的系统岗位（幂等，只当不存在时插入）
DO $$
DECLARE
    seq_name text;
    item RECORD;
BEGIN
    FOR item IN
        SELECT * FROM (VALUES
            ('站长', '部门正职（权限等同部长）', '部长'),
            ('副站长', '部门副职（权限等同副部长）', '副部长'),
            ('理事长', '大社团正职（权限等同部长）', '部长'),
            ('副理事长', '大社团副职（权限等同副部长）', '副部长'),
            ('主席', '大社团正职（权限等同部长）', '部长'),
            ('副主席', '大社团副职（权限等同副部长）', '副部长'),
            ('主任', '小社团正职（权限等同部长）', '部长'),
            ('副主任', '小社团副职（权限等同副部长）', '副部长')
        ) AS t(name, description, level)
    LOOP
        IF NOT EXISTS (
            SELECT 1 FROM public.sys_position WHERE name = item.name
        ) THEN
            seq_name := pg_get_serial_sequence('public.sys_position', 'id');
            IF seq_name IS NOT NULL THEN
                PERFORM setval(
                    seq_name,
                    (SELECT COALESCE(MAX(id), 0) + 1 FROM public.sys_position),
                    false
                );
            END IF;

            INSERT INTO public.sys_position (name, description, level, status)
            VALUES (item.name, item.description, item.level, 1);
        ELSE
            UPDATE public.sys_position
            SET level = item.level
            WHERE name = item.name
              AND (level IS NULL OR level = '' OR level = name);
        END IF;
    END LOOP;
END $$;

-- =========================================================
-- 3. 部门加分申请表 department_score_apply
-- =========================================================
CREATE TABLE IF NOT EXISTS public.department_score_apply (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    student_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    score_type SMALLINT NOT NULL,
    score NUMERIC(10, 2) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(1000),
    evidence_url VARCHAR(1000),
    status SMALLINT NOT NULL DEFAULT 0,
    reviewer_id BIGINT,
    review_comment VARCHAR(1000),
    review_time TIMESTAMP WITHOUT TIME ZONE,
    create_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_department_score_apply PRIMARY KEY (id),
    CONSTRAINT ck_department_score_apply_type CHECK (score_type IN (-1, 1)),
    CONSTRAINT ck_department_score_apply_score CHECK (score > 0),
    CONSTRAINT ck_department_score_apply_status CHECK (status IN (0, 1, 2))
);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_dsa_student') THEN
        ALTER TABLE public.department_score_apply ADD CONSTRAINT fk_dsa_student FOREIGN KEY (student_id) REFERENCES public.sys_user(id);
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_dsa_dept') THEN
        ALTER TABLE public.department_score_apply ADD CONSTRAINT fk_dsa_dept FOREIGN KEY (department_id) REFERENCES public.department(id);
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_dsa_reviewer') THEN
        ALTER TABLE public.department_score_apply ADD CONSTRAINT fk_dsa_reviewer FOREIGN KEY (reviewer_id) REFERENCES public.sys_user(id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_dsa_student ON public.department_score_apply(student_id);
CREATE INDEX IF NOT EXISTS idx_dsa_dept ON public.department_score_apply(department_id);
CREATE INDEX IF NOT EXISTS idx_dsa_status ON public.department_score_apply(status);
CREATE INDEX IF NOT EXISTS idx_dsa_reviewer ON public.department_score_apply(reviewer_id);
CREATE INDEX IF NOT EXISTS idx_dsa_create_time ON public.department_score_apply(create_time);

-- =========================================================
-- 4.部门加分模板 department_score_template
-- =========================================================
CREATE TABLE IF NOT EXISTS department_score_template (
    id BIGSERIAL PRIMARY KEY,
    department_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(1000),
    score_type SMALLINT NOT NULL,
    score NUMERIC(10,2) NOT NULL,
    status SMALLINT NOT NULL DEFAULT 1,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =========================================================
-- 5. 历史库 / 旧脚本字段补齐（幂等，可重复执行）
--
-- CREATE TABLE IF NOT EXISTS 不会给「已存在」的表补字段，
-- 而 Java 实体里的字段比本脚本更全，所以旧库（早期 init.sql 建的库）
-- 会缺列，缺列时报：
--
--   ERROR: column "xxx" of relation "yyy" does not exist
--
-- 下面统一补齐，字段已存在则自动跳过，
-- 不会删除、不会覆盖任何数据。
-- =========================================================

-- 5.1 测评规则 score_rule
--
-- 历史库可能还保留已废弃的 category（自由文本分类，如：德育/学业/文体），
-- 而现行业务已统一改用 score_type（1=加分，-1=减分）。
--
-- 修复要点：
--   1. 先补齐 score_type 列；
--   2. 在删除 category 之前，把它的业务语义幂等回填到 score_type，
--      否则重复部署时会先 DROP 再补列，导致历史规则丢失、score_type 为空；
--   3. 回填完成后才安全删除旧列（不可逆操作放最后）。
-- 全程幂等：category 已不存在、或 score_type 已填时，不会覆盖任何数据。
ALTER TABLE public.score_rule
    ADD COLUMN IF NOT EXISTS score_type SMALLINT NULL;

DO $$
BEGIN
    -- 仅当历史 category 列仍然存在时，才依据其语义回填
    IF EXISTS (
        SELECT 1
          FROM information_schema.columns
         WHERE table_schema = 'public'
           AND table_name = 'score_rule'
           AND column_name = 'category'
    ) THEN
        -- 减分类规则：category 中含“减”或“扣”字
        UPDATE public.score_rule
           SET score_type = -1
         WHERE score_type IS NULL
           AND category IS NOT NULL
           AND (category LIKE '%减%' OR category LIKE '%扣%');

        -- 其余（含“加”字，以及德育/学业/文体等默认加分项）回填为加分
        UPDATE public.score_rule
           SET score_type = 1
         WHERE score_type IS NULL;
    END IF;
END $$;

-- 兜底：其它历史来源导致的 score_type 为空，统一按加分默认值回填
UPDATE public.score_rule
   SET score_type = 1
 WHERE score_type IS NULL;

-- 语义已迁移到 score_type，旧分类列不再被代码使用，安全删除
ALTER TABLE public.score_rule
    DROP COLUMN IF EXISTS category;

ALTER TABLE public.score_rule
    ADD COLUMN IF NOT EXISTS department_id BIGINT NULL;

CREATE INDEX IF NOT EXISTS idx_score_rule_department_id
    ON public.score_rule(department_id);

-- 5.2 个人加分申报 score_apply（申报 -> 初审 -> 终审）
ALTER TABLE public.score_apply
    ADD COLUMN IF NOT EXISTS apply_type VARCHAR(30);

ALTER TABLE public.score_apply
    ADD COLUMN IF NOT EXISTS preliminary_status SMALLINT;

ALTER TABLE public.score_apply
    ADD COLUMN IF NOT EXISTS preliminary_reviewer_id BIGINT;

ALTER TABLE public.score_apply
    ADD COLUMN IF NOT EXISTS preliminary_review_time TIMESTAMP WITHOUT TIME ZONE;

ALTER TABLE public.score_apply
    ADD COLUMN IF NOT EXISTS final_status SMALLINT;

ALTER TABLE public.score_apply
    ADD COLUMN IF NOT EXISTS final_reviewer_id BIGINT;

ALTER TABLE public.score_apply
    ADD COLUMN IF NOT EXISTS final_review_time TIMESTAMP WITHOUT TIME ZONE;

-- 个人证书申报不选择规则，rule_id 必须允许为空
ALTER TABLE public.score_apply
    ALTER COLUMN rule_id DROP NOT NULL;

-- 5.3 成绩记录 score_record（1 = 有效，0 = 作废）
ALTER TABLE public.score_record
    ADD COLUMN IF NOT EXISTS status SMALLINT DEFAULT 1;

-- 个人证书生成正式成绩时不绑定规则（ruleId 为空），
-- rule_id 必须允许为空，否则终审通过时写入会失败
ALTER TABLE public.score_record
    ALTER COLUMN rule_id DROP NOT NULL;

-- 5.4 用户 sys_user（1 = 首次登录需要改密）
ALTER TABLE public.sys_user
    ADD COLUMN IF NOT EXISTS first_login SMALLINT DEFAULT 0;

-- 5.4.0 单账号登录会话标识
--
-- 同一账号同一时间只允许一处登录：
-- 登录时写入新的会话 ID，Token 中携带同样的 sid，
-- 两者不一致即视为旧会话，立即失效。
-- 只新增列，不回填、不修改任何历史数据。
ALTER TABLE public.sys_user
    ADD COLUMN IF NOT EXISTS active_session_id VARCHAR(64);

-- 5.4.1 困难学生标识（1 = 困难学生，0 = 普通学生）
--
-- 由辅导员端「导入困难学生名单」维护，
-- 用于比赛（个人证书）按困难学生 / 普通学生筛选。
-- 只新增列并给存量数据回填默认值，不修改、不删除任何业务数据。
ALTER TABLE public.sys_user
    ADD COLUMN IF NOT EXISTS poverty_status SMALLINT NOT NULL DEFAULT 0;

-- 5.4.2 学生软删除（回收站）
--
-- 删除学生只标记，不物理删除：
-- 历史成绩、加减分、获奖、活动参与和审核记录全部保留。
-- NOT NULL DEFAULT 0 会给存量数据回填 0（正常），
-- 不修改、不删除任何已有业务数据。
ALTER TABLE public.sys_user
    ADD COLUMN IF NOT EXISTS deleted SMALLINT NOT NULL DEFAULT 0;

ALTER TABLE public.sys_user
    ADD COLUMN IF NOT EXISTS deleted_time TIMESTAMP WITHOUT TIME ZONE;

ALTER TABLE public.sys_user
    ADD COLUMN IF NOT EXISTS deleted_by BIGINT;

ALTER TABLE public.sys_user
    ADD COLUMN IF NOT EXISTS delete_reason VARCHAR(500);

-- 回收站列表按 deleted 过滤，补一个索引
CREATE INDEX IF NOT EXISTS idx_sys_user_deleted
    ON public.sys_user (deleted);

-- 5.5 部门申报 department_score_apply（部门初审 -> 辅导员终审）
ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS applicant_id BIGINT;

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS template_id BIGINT;

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS review_remark VARCHAR(1000);

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS final_status SMALLINT;

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS final_reviewer_id BIGINT;

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS final_review_remark VARCHAR(1000);

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS final_review_time TIMESTAMP WITHOUT TIME ZONE;

-- 活动日期：Excel 批量导入部门申报时写入；单条申报可以为空
ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS activity_date DATE;

-- 凭证材料（可选）：部门副部长 / 部长申报时上传的 Word / PDF / 图片地址
-- 只新增列，不回填、不修改任何历史数据
ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS evidence_url VARCHAR(1000);

-- ==========================================
-- 5.6 成绩记录来源唯一约束
--
-- 同一业务来源（source_type + source_id）只允许生成一条成绩记录，
-- 从数据库层面防止终审并发重复计分。
--
-- 使用局部唯一索引：source_id 为空的历史/导入记录不受影响。
-- ==========================================
CREATE UNIQUE INDEX IF NOT EXISTS uk_score_record_source
    ON public.score_record(source_type, source_id)
    WHERE source_id IS NOT NULL;

-- ==========================================
-- 5.7 同部门评分规则唯一约束
--
-- 规则的业务身份是「部门 + 名称 + 加分/减分类型 + 分值」，
-- 与 department_score_template 的身份定义保持一致。
-- 因此同一部门允许存在同名但类型/分值不同的规则，
-- 例如「教室卫生检查：卫生优良」可以同时有 +0.5 / +1 / +1.5。
--
-- 旧索引 uk_score_rule_dept_name 只按 部门 + 名称 唯一，
-- 会阻止同名不同分值的规则落库，这里做幂等替换。
-- 只删除索引，不改动任何规则数据。
--
-- 使用局部唯一索引：department_id 为空的记录不受影响。
-- （score_type 为空的历史数据在 PostgreSQL 唯一索引中互不冲突）
-- ==========================================
DROP INDEX IF EXISTS public.uk_score_rule_dept_name;

CREATE UNIQUE INDEX IF NOT EXISTS uk_score_rule_dept_name_score
    ON public.score_rule(department_id, name, score_type, score)
    WHERE department_id IS NOT NULL;

-- ==========================================
-- 5.8 高级辅导员岗位种子数据
--
-- 高级辅导员是辅导员端的一个岗位：
--   1. 可以导出全年级 / 各部门 / 各班的加减分汇总；
--   2. 可以直接删除学生成绩（无需审核）。
--
-- 注意：审核档案部成员提交的成绩删除申请
-- 只开放给「分管档案部的辅导员」（与管理员），
-- 高级辅导员不具备该审核权。
--
-- sys_position 没有 UNIQUE(name)，这里用 NOT EXISTS 保证幂等，
-- 重复部署不会重复插入，也不会覆盖已有岗位。
-- 只新增岗位，不改动任何已有岗位或用户岗位关系。
--
-- 注意：历史岗位数据可能以显式 id 写入，BIGSERIAL 序列会滞留在 1，
-- 直接 INSERT 会撞 sys_position_pkey。因此插入前先把序列对齐到 MAX(id) + 1。
-- ==========================================
DO $$
DECLARE
    seq_name text;
BEGIN
    IF NOT EXISTS (SELECT 1 FROM public.sys_position WHERE name = '高级辅导员') THEN
        seq_name := pg_get_serial_sequence('public.sys_position', 'id');
        IF seq_name IS NOT NULL THEN
            PERFORM setval(
                seq_name,
                (SELECT COALESCE(MAX(id), 0) + 1 FROM public.sys_position),
                false
            );
        END IF;

        INSERT INTO public.sys_position (name, description, status)
        VALUES ('高级辅导员', '高级辅导员（可跨年级 / 部门 / 班级导出）', 1);
    END IF;
END $$;

-- ==========================================
-- 5.9 成绩删除申请表 score_record_delete_apply
--
-- 档案部部长 / 副部长删除学生加减分时，先提交删除申请，
-- 由「分管档案部的辅导员」审核通过后，
-- 才真正执行逻辑删除（status = 0、admin_hidden = 1）。
--
-- status 含义：
--   0 = 待审核
--   1 = 已通过（管理员 / 审核人已执行删除）
--   2 = 已驳回
-- ==========================================
CREATE TABLE IF NOT EXISTS public.score_record_delete_apply (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    score_record_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    applicant_id BIGINT NOT NULL,
    reason VARCHAR(500),
    status SMALLINT NOT NULL DEFAULT 0,
    reviewer_id BIGINT,
    review_remark VARCHAR(500),
    review_time TIMESTAMP WITHOUT TIME ZONE,
    create_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_score_record_delete_apply PRIMARY KEY (id),
    CONSTRAINT ck_score_record_delete_apply_status CHECK (status IN (0, 1, 2))
);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_score_delete_apply_record') THEN
        ALTER TABLE public.score_record_delete_apply
            ADD CONSTRAINT fk_score_delete_apply_record
            FOREIGN KEY (score_record_id) REFERENCES public.score_record(id);
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_score_delete_apply_student') THEN
        ALTER TABLE public.score_record_delete_apply
            ADD CONSTRAINT fk_score_delete_apply_student
            FOREIGN KEY (student_id) REFERENCES public.sys_user(id);
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_score_delete_apply_applicant') THEN
        ALTER TABLE public.score_record_delete_apply
            ADD CONSTRAINT fk_score_delete_apply_applicant
            FOREIGN KEY (applicant_id) REFERENCES public.sys_user(id);
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_score_delete_apply_reviewer') THEN
        ALTER TABLE public.score_record_delete_apply
            ADD CONSTRAINT fk_score_delete_apply_reviewer
            FOREIGN KEY (reviewer_id) REFERENCES public.sys_user(id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_score_delete_apply_status
    ON public.score_record_delete_apply(status);

CREATE INDEX IF NOT EXISTS idx_score_delete_apply_applicant
    ON public.score_record_delete_apply(applicant_id);

CREATE INDEX IF NOT EXISTS idx_score_delete_apply_record
    ON public.score_record_delete_apply(score_record_id);

-- 同一条成绩记录同一时间只允许存在一条待审核申请，
-- 从数据库层面防止档案部成员并发重复提交。
CREATE UNIQUE INDEX IF NOT EXISTS uk_score_delete_apply_pending
    ON public.score_record_delete_apply(score_record_id)
    WHERE status = 0;

-- ==========================================
-- 5.10 部门申报「档案部审核」环节
--
-- 部门加减分申报的审核链路由三段扩展为四段：
--   干事 / 副部长 / 部长 提交
--     -> 部门副部长 / 部长 初审
--     -> 档案部副部长 / 部长 审核
--     -> 辅导员 终审 -> 生成正式成绩
--
-- archive_status 含义：
--   0 = 待档案部审核
--   1 = 档案部审核通过（可进入辅导员待终审列表）
--   2 = 档案部审核驳回
--
-- 注意：
--   1. 补列与「一次性回填」必须包在同一个 DO 块中，
--      只在列不存在（首次执行）时回填，重复部署不会再次回填、
--      也不会覆盖运行中的审核状态；
--   2. 回填口径：补列前已经通过部门初审（status = 1）的存量申报，
--      视为已通过档案部审核，避免历史数据被卡在新环节之前；
--      其余存量数据（status <> 1）保持默认值 0；
--   3. 全程只新增列 / 约束 / 索引，不修改、不删除任何业务数据。
-- ==========================================
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
          FROM information_schema.columns
         WHERE table_schema = 'public'
           AND table_name = 'department_score_apply'
           AND column_name = 'archive_status'
    ) THEN
        ALTER TABLE public.department_score_apply
            ADD COLUMN archive_status SMALLINT NOT NULL DEFAULT 0;

        UPDATE public.department_score_apply
           SET archive_status = 1
         WHERE status = 1;
    END IF;
END $$;

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS archive_reviewer_id BIGINT;

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS archive_review_remark VARCHAR(1000);

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS archive_review_time TIMESTAMP WITHOUT TIME ZONE;

-- =========================================================
-- 社团审核链路（仅小社团申报使用）
--
-- big_club_status：
--   NULL = 不经过大社团审核（部门 / 大社团负责人提交）
--   0    = 待大社团审核
--   1    = 大社团审核通过
--   2    = 大社团驳回
--
-- 小社团申报必须大社团审核通过后，才能进入档案部审核。
-- 只新增列，不回填、不修改任何历史数据；历史部门申报的该字段保持 NULL，
-- 因此原有部门流程完全不受影响。
-- =========================================================
ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS big_club_status SMALLINT;

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS big_club_reviewer_id BIGINT;

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS big_club_review_remark VARCHAR(1000);

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS big_club_review_time TIMESTAMP WITHOUT TIME ZONE;

-- =========================================================
-- 活动批量加分申报
--
-- 一场活动一条活动记录，每名学生各生成一条
-- department_score_apply 明细（独立审核、独立成统）。
-- 与原有部门加减分申报并存，不修改原有字段与流程。
-- =========================================================
CREATE TABLE IF NOT EXISTS public.department_score_activity (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    name VARCHAR(200) NOT NULL,
    department_id BIGINT NOT NULL,
    organizer_id BIGINT,
    activity_date DATE,
    location VARCHAR(255),
    organizers VARCHAR(500),
    evidence_url VARCHAR(1000),
    description VARCHAR(1000),
    create_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_department_score_activity PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_dsa_activity_department
    ON public.department_score_activity(department_id);

CREATE INDEX IF NOT EXISTS idx_dsa_activity_name
    ON public.department_score_activity(name);

ALTER TABLE public.department_score_apply
    ADD COLUMN IF NOT EXISTS activity_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_dsa_apply_activity
    ON public.department_score_apply(activity_id);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_dsa_archive_status') THEN
        ALTER TABLE public.department_score_apply
            ADD CONSTRAINT ck_dsa_archive_status CHECK (archive_status IN (0, 1, 2));
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_dsa_archive_status
    ON public.department_score_apply(archive_status);

-- =========================================================
-- 5.7 贫困生管理（仅指定辅导员可见）
--
-- 仅「邹老师」端使用，不改变任何既有业务：
--   1. sys_user 增加 poverty_level（0 普通 / 1 困难 / 2 特殊困难）
--      与 major（专业），poverty_status 仍保持 1 = 困难学生，
--      既有按 poverty_status 的筛选与统计完全不受影响；
--   2. poverty_activity 记录贫困生参加活动情况；
--   3. poverty_grade 记录学生成绩，用于班级排名 / 专业排名。
-- 全部为增量 DDL，不删除、不修改任何存量数据。
-- =========================================================

ALTER TABLE public.sys_user
    ADD COLUMN IF NOT EXISTS poverty_level SMALLINT NOT NULL DEFAULT 0;

ALTER TABLE public.sys_user
    ADD COLUMN IF NOT EXISTS major VARCHAR(100);

COMMENT ON COLUMN public.sys_user.poverty_level IS
    '贫困等级：0 = 普通学生，1 = 困难，2 = 特殊困难';

CREATE TABLE IF NOT EXISTS public.poverty_activity (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    student_id BIGINT,
    student_no VARCHAR(32) NOT NULL,
    real_name VARCHAR(64),
    class_name VARCHAR(64),
    activity_name VARCHAR(200) NOT NULL,
    activity_date DATE,
    remark VARCHAR(255),
    importer_id BIGINT,
    create_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_poverty_activity PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_poverty_activity_student
    ON public.poverty_activity(student_no);

CREATE INDEX IF NOT EXISTS idx_poverty_activity_date
    ON public.poverty_activity(activity_date);

CREATE TABLE IF NOT EXISTS public.poverty_grade (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    student_id BIGINT,
    student_no VARCHAR(32) NOT NULL,
    real_name VARCHAR(64),
    class_name VARCHAR(64),
    major VARCHAR(100),
    semester VARCHAR(50) NOT NULL DEFAULT '',
    study_score NUMERIC(6, 2),
    comprehensive_score NUMERIC(6, 2),
    importer_id BIGINT,
    create_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_poverty_grade PRIMARY KEY (id)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_poverty_grade_student_semester
    ON public.poverty_grade(student_no, semester);

CREATE INDEX IF NOT EXISTS idx_poverty_grade_class
    ON public.poverty_grade(class_name);

CREATE INDEX IF NOT EXISTS idx_poverty_grade_major
    ON public.poverty_grade(major);

-- =========================================================
-- 5.7.1 贫困生成绩导入支持「自带排名」
--
-- 学院成绩一览表通常已含班级排名 / 专业排名，
-- 这里增加 8 个可空列用于保存导入的排名与总人数；
-- 未填写时仍由系统按已导入成绩自动计算。
-- 全部为增量 DDL，不修改、不删除存量数据。
-- =========================================================

ALTER TABLE public.poverty_grade
    ADD COLUMN IF NOT EXISTS class_rank_study INTEGER;

ALTER TABLE public.poverty_grade
    ADD COLUMN IF NOT EXISTS class_size_study INTEGER;

ALTER TABLE public.poverty_grade
    ADD COLUMN IF NOT EXISTS major_rank_study INTEGER;

ALTER TABLE public.poverty_grade
    ADD COLUMN IF NOT EXISTS major_size_study INTEGER;

ALTER TABLE public.poverty_grade
    ADD COLUMN IF NOT EXISTS class_rank_comprehensive INTEGER;

ALTER TABLE public.poverty_grade
    ADD COLUMN IF NOT EXISTS class_size_comprehensive INTEGER;

ALTER TABLE public.poverty_grade
    ADD COLUMN IF NOT EXISTS major_rank_comprehensive INTEGER;

ALTER TABLE public.poverty_grade
    ADD COLUMN IF NOT EXISTS major_size_comprehensive INTEGER;

-- =========================================================
-- 5.8 科研申报 / 大创项目申报
--
-- 与个人证书申报共用 score_apply 与同一套审核流程，
-- 仅通过 project_type 区分具体申报板块：
--   AWARD      = 个人证书（既有数据默认值）
--   RESEARCH   = 科研申报
--   INNOVATION = 大创项目申报
-- 增量 DDL，不改存量数据。
-- =========================================================

ALTER TABLE public.score_apply
    ADD COLUMN IF NOT EXISTS project_type VARCHAR(20) NOT NULL DEFAULT 'AWARD';

CREATE INDEX IF NOT EXISTS idx_score_apply_project_type
    ON public.score_apply(project_type);
