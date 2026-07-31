CREATE TABLE scrum_cards (
	card_id			serial primary key,
	org_id			integer not null references orgs,
	entity_id		integer not null references entitys,
	category		varchar(50) not null,
	title			varchar(240) not null,
	description		text,
	priority		varchar(50) default 'Medium' not null,
	assignee		varchar(100),
	color_label		varchar(50) default 'blue' not null,
	sort_order		integer default 0 not null,
	created_at		timestamp default current_timestamp not null
);

CREATE INDEX scrum_cards_org_id ON scrum_cards (org_id);
CREATE INDEX scrum_cards_entity_id ON scrum_cards (entity_id);
CREATE INDEX scrum_cards_category ON scrum_cards (category);
