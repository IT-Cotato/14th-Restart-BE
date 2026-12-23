-- 카카오 회원도 같은 테이블을 쓰므로 password, name, birth_date는 NULL을 허용한다. 이메일 가입의 필수 여부는 API에서 검증한다.
CREATE TABLE `user` (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    email      VARCHAR(255) NOT NULL,
    password   VARCHAR(100) NULL COMMENT 'BCrypt 해시',
    name       VARCHAR(50)  NULL,
    birth_date DATE         NULL,
    role       VARCHAR(20)  NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_email UNIQUE (email)
);

-- 동의 항목이 늘어도 스키마를 바꾸지 않도록 type은 ENUM이 아닌 문자열로 둔다.
CREATE TABLE user_agreement (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    type       VARCHAR(50) NOT NULL,
    version    VARCHAR(20) NOT NULL,
    agreed_at  DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_agreement_user_id_type_version UNIQUE (user_id, type, version),
    CONSTRAINT fk_user_agreement_user_id FOREIGN KEY (user_id) REFERENCES `user` (id)
);
