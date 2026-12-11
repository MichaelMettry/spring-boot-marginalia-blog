-- Marginalia baseline schema.
-- Hibernate only validates this schema (spring.jpa.hibernate.ddl-auto=validate); it never changes it.
-- All timestamps are timestamptz and are written by the application in UTC.

create table users (
    id         uuid         primary key,
    email      varchar(255) not null,
    password   varchar(255) not null,
    name       varchar(100) not null,
    role       varchar(20)  not null,
    enabled    boolean      not null default true,
    created_at timestamptz  not null,
    constraint uq_users_email unique (email),
    constraint ck_users_role check (role in ('AUTHOR', 'EDITOR', 'ADMIN'))
);

create table categories (
    id   uuid         primary key,
    name varchar(255) not null,
    constraint uq_categories_name unique (name)
);

create table tags (
    id   uuid         primary key,
    name varchar(255) not null,
    constraint uq_tags_name unique (name)
);

create table posts (
    id            uuid         primary key,
    title         varchar(255) not null,
    content       text         not null,
    status        varchar(20)  not null,
    reading_time  integer      not null,
    author_id     uuid         not null references users (id),
    category_id   uuid         not null references categories (id),
    created_at    timestamptz  not null,
    updated_at    timestamptz  not null,
    published_at  timestamptz,
    scheduled_for timestamptz,
    version       bigint       not null default 0,
    constraint ck_posts_status check (status in
        ('DRAFT', 'IN_REVIEW', 'CHANGES_REQUESTED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    constraint ck_posts_scheduled check (status <> 'SCHEDULED' or scheduled_for is not null),
    constraint ck_posts_published check (status <> 'PUBLISHED' or published_at is not null)
);

create table post_tags (
    post_id uuid not null references posts (id) on delete cascade,
    tag_id  uuid not null references tags (id),
    primary key (post_id, tag_id)
);

-- One row per workflow transition: this is both the review conversation and the audit trail.
create table post_events (
    id          uuid        primary key,
    post_id     uuid        not null references posts (id) on delete cascade,
    actor_id    uuid        references users (id),  -- null for system actions such as scheduled publishing
    action      varchar(20) not null,
    from_status varchar(20) not null,
    to_status   varchar(20) not null,
    comment     text,
    created_at  timestamptz not null
);

-- Public listing: newest published posts first.
create index idx_posts_status_published on posts (status, published_at desc);
-- "My posts" and the review queue.
create index idx_posts_author on posts (author_id, updated_at desc);
create index idx_posts_category on posts (category_id);
-- The scheduler only ever looks at scheduled posts.
create index idx_posts_due on posts (scheduled_for) where status = 'SCHEDULED';
create index idx_post_tags_tag on post_tags (tag_id);
create index idx_post_events_post on post_events (post_id, created_at);
