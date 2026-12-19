-- Системные категории. Название на нужном языке берётся из messages*.properties по коду (category.<code>).
insert into category (user_id, code, name, icon, color) values
    (null, 'groceries',     'Продукты',          'basket',            '#2e7d32'),
    (null, 'cafe',          'Кафе и рестораны',  'cup-hot',           '#ef6c00'),
    (null, 'transport',     'Транспорт',         'bus-front',         '#1565c0'),
    (null, 'fuel',          'Топливо',           'fuel-pump',         '#455a64'),
    (null, 'health',        'Здоровье',          'heart-pulse',       '#c62828'),
    (null, 'utilities',     'Коммунальные',      'lightning-charge',  '#f9a825'),
    (null, 'communication', 'Связь и интернет',  'phone',             '#00838f'),
    (null, 'clothing',      'Одежда и обувь',    'bag',               '#6a1b9a'),
    (null, 'home',          'Дом и быт',         'house',             '#795548'),
    (null, 'entertainment', 'Развлечения',       'film',              '#d81b60'),
    (null, 'education',     'Образование',       'book',              '#3949ab'),
    (null, 'beauty',        'Красота и уход',    'stars',             '#ad1457'),
    (null, 'gifts',         'Подарки',           'gift',              '#00897b'),
    (null, 'other',         'Прочее',            'three-dots',        '#757575');
