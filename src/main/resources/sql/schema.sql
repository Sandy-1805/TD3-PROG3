--1--
create type dish_type as enum ('STARTER', 'MAIN', 'DESSERT');

--2--
create table dish
(
    id        serial primary key,
    name      varchar(255),
    dish_type dish_type
);
--3--
create type ingredient_category as enum ('VEGETABLE', 'ANIMAL', 'MARINE', 'DAIRY', 'OTHER');
--4--
create table ingredient
(
    id       serial primary key,
    name     varchar(255),
    price    numeric(10, 2),
    category ingredient_category,
    id_dish  int references dish (id)
);

--7--
alter table dish
    add column if not exists price numeric(10, 2);

alter table ingredient
    add column if not exists required_quantity numeric(10, 2);