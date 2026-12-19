-- Системные правила автокатегоризации: ключевые слова (начало слова, без учёта регистра).
-- Чем выше priority, тем раньше проверяется правило. Пользователь может добавить свои правила в интерфейсе.

-- fuel
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'азс', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'бензин', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'аи 92', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'аи 95', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'аи 98', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'аи92', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'аи95', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'дизел', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'дт евро', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'газпромнефть', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'заправк', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'топлив', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'fuel', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'petrol', 'KEYWORD', 30, true from category where code = 'fuel' and user_id is null;

-- health
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'аптек', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'лекарств', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'таблет', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'капсул', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'витамин', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'сироп', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'мазь', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'бинт', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'шприц', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'клиник', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'стомат', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'анализ', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'медицин', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'pharmacy', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'неман', 'KEYWORD', 20, true from category where code = 'health' and user_id is null;

-- utilities
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'коммунал', 'KEYWORD', 20, true from category where code = 'utilities' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'электроэнерг', 'KEYWORD', 20, true from category where code = 'utilities' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'водоканал', 'KEYWORD', 20, true from category where code = 'utilities' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'теплоснаб', 'KEYWORD', 20, true from category where code = 'utilities' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'отоплен', 'KEYWORD', 20, true from category where code = 'utilities' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'вывоз мусора', 'KEYWORD', 20, true from category where code = 'utilities' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'кыргызгаз', 'KEYWORD', 20, true from category where code = 'utilities' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'северэлектро', 'KEYWORD', 20, true from category where code = 'utilities' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'квартплат', 'KEYWORD', 20, true from category where code = 'utilities' and user_id is null;

-- communication
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'мегаком', 'KEYWORD', 20, true from category where code = 'communication' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'megacom', 'KEYWORD', 20, true from category where code = 'communication' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'билайн', 'KEYWORD', 20, true from category where code = 'communication' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'beeline', 'KEYWORD', 20, true from category where code = 'communication' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'мобильн', 'KEYWORD', 20, true from category where code = 'communication' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'сотов', 'KEYWORD', 20, true from category where code = 'communication' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'интернет', 'KEYWORD', 20, true from category where code = 'communication' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'связь', 'KEYWORD', 20, true from category where code = 'communication' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'баланс телефона', 'KEYWORD', 20, true from category where code = 'communication' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'aknet', 'KEYWORD', 20, true from category where code = 'communication' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'сайма', 'KEYWORD', 20, true from category where code = 'communication' and user_id is null;

-- transport
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'такси', 'KEYWORD', 20, true from category where code = 'transport' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'taxi', 'KEYWORD', 20, true from category where code = 'transport' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'yandex go', 'KEYWORD', 20, true from category where code = 'transport' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'яндекс go', 'KEYWORD', 20, true from category where code = 'transport' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'автобус', 'KEYWORD', 20, true from category where code = 'transport' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'маршрут', 'KEYWORD', 20, true from category where code = 'transport' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'троллейбус', 'KEYWORD', 20, true from category where code = 'transport' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'метро', 'KEYWORD', 20, true from category where code = 'transport' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'проезд', 'KEYWORD', 20, true from category where code = 'transport' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'парковк', 'KEYWORD', 20, true from category where code = 'transport' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'каршеринг', 'KEYWORD', 20, true from category where code = 'transport' and user_id is null;

-- cafe
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'кафе', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'ресторан', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'кофейн', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'кофе', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'coffee', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'пицц', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'бургер', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'шаурм', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'донер', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'лагман', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'плов', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'самса', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'фастфуд', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'столов', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'чайхан', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'kfc', 'KEYWORD', 15, true from category where code = 'cafe' and user_id is null;

-- clothing
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'одежд', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'обув', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'футболк', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'куртк', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'джинс', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'брюк', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'плать', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'кроссовк', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'носк', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'рубашк', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'свитер', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'пальто', 'KEYWORD', 10, true from category where code = 'clothing' and user_id is null;

-- beauty
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'салон красоты', 'KEYWORD', 10, true from category where code = 'beauty' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'парикмах', 'KEYWORD', 10, true from category where code = 'beauty' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'маникюр', 'KEYWORD', 10, true from category where code = 'beauty' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'косметик', 'KEYWORD', 10, true from category where code = 'beauty' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'шампун', 'KEYWORD', 10, true from category where code = 'beauty' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'бальзам для волос', 'KEYWORD', 10, true from category where code = 'beauty' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'крем', 'KEYWORD', 10, true from category where code = 'beauty' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'духи', 'KEYWORD', 10, true from category where code = 'beauty' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'парфюм', 'KEYWORD', 10, true from category where code = 'beauty' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'дезодорант', 'KEYWORD', 10, true from category where code = 'beauty' and user_id is null;

-- home
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'хозтовар', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'хозяйств', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'бытов', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'посуд', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'моющ', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'стиральн', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'порошок', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'чистящ', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'губк', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'салфет', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'туалетн', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'мебел', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'ремонт', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'лампочк', 'KEYWORD', 10, true from category where code = 'home' and user_id is null;

-- entertainment
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'кино', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'cinema', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'театр', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'концерт', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'музей', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'боулинг', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'бильярд', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'игр', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'steam', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'netflix', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'spotify', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'youtube premium', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'аттракцион', 'KEYWORD', 10, true from category where code = 'entertainment' and user_id is null;

-- education
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'книг', 'KEYWORD', 10, true from category where code = 'education' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'курс', 'KEYWORD', 10, true from category where code = 'education' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'учеб', 'KEYWORD', 10, true from category where code = 'education' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'канцел', 'KEYWORD', 10, true from category where code = 'education' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'тетрад', 'KEYWORD', 10, true from category where code = 'education' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'ручк', 'KEYWORD', 10, true from category where code = 'education' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'школ', 'KEYWORD', 10, true from category where code = 'education' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'универс', 'KEYWORD', 10, true from category where code = 'education' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'репетитор', 'KEYWORD', 10, true from category where code = 'education' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'обучен', 'KEYWORD', 10, true from category where code = 'education' and user_id is null;

-- gifts
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'подар', 'KEYWORD', 10, true from category where code = 'gifts' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'цветы', 'KEYWORD', 10, true from category where code = 'gifts' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'букет', 'KEYWORD', 10, true from category where code = 'gifts' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'открытк', 'KEYWORD', 10, true from category where code = 'gifts' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'сувенир', 'KEYWORD', 10, true from category where code = 'gifts' and user_id is null;

-- groceries
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'продукт', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'супермаркет', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'маркет', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'гипермаркет', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'молок', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'хлеб', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'батон', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'лепешк', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'сыр', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'масло', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'кефир', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'йогурт', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'творог', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'сметан', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'яйц', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'мясо', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'говядин', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'баранин', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'курин', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'колбас', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'сосиск', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'рыб', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'фрукт', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'овощ', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'картоф', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'морков', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'лук', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'помидор', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'огурц', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'яблок', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'банан', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'сахар', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'мука', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'рис', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'крупа', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'гречк', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'макарон', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'чай', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'конфет', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'шоколад', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'печень', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'вода питьев', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'сок', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'напит', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'береке', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'globus', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'глобус', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'фрунзе', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
insert into category_rule (user_id, category_id, pattern, match_type, priority, active) select null, id, 'народный', 'KEYWORD', 5, true from category where code = 'groceries' and user_id is null;
