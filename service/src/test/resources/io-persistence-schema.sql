-- JPA 级联维护测试用的 SQLite 表结构。
-- 关键：id 必须写成 integer primary key（rowid 别名），否则 Hibernate 在 SQLite 上
-- 自动建表时生成的 id 列不是 rowid 别名，insert 后 last_insert_rowid() 与行内 id 对不上。
drop table if exists timer_task_ignore;
drop table if exists switch_timer_task_rule;
drop table if exists switch;
drop table if exists serial_ids;
drop table if exists serial_device;
drop table if exists pi_io_list;
drop table if exists io_use_view;
drop table if exists pi_io;
drop table if exists device;

create table device (
    deleted boolean default false not null,
    version integer not null,
    id integer primary key,
    switch_id bigint,
    name varchar(255),
    type_code varchar(255)
);

create table switch (
    deleted boolean default false not null,
    version integer not null,
    di bigint unique,
    do bigint unique,
    id integer primary key,
    di_trigger_method varchar(255) not null,
    do_trigger_method varchar(255) not null
);

create table pi_io (
    address integer,
    deleted boolean default false not null,
    version integer not null,
    id integer primary key,
    description varchar(255),
    driver_board varchar(255),
    feature varchar(255)
);

create table io_use_view (
    device_id bigint,
    io_id bigint not null,
    primary key (io_id)
);

create table serial_device (
    deleted boolean default false not null,
    version integer not null,
    id integer primary key,
    com_address varchar(255)
);

create table serial_ids (
    device_id bigint not null,
    serial_id bigint not null,
    primary key (device_id, serial_id)
);

create table pi_io_list (
    io_id bigint not null,
    serial_device_id bigint not null,
    primary key (io_id, serial_device_id)
);

create table switch_timer_task_rule (
    day integer not null,
    deleted boolean default false not null,
    enable boolean not null,
    open boolean not null,
    version integer not null,
    device_id bigint,
    duration bigint not null,
    id integer primary key,
    time varchar(255)
);

create table timer_task_ignore (
    deleted boolean default false not null,
    version integer not null,
    device_id bigint,
    id integer primary key,
    ignore_date varchar(255)
);
