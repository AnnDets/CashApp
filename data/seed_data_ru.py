"""
Скрипт заполнения данных для CashApp.
Создаёт пользователя, счета, категории, места и 10 000 операций.
Все данные на русском языке.

При регистрации триггер автоматически создаёт:
  - 1 счёт «Наличные» (BYN)
  - 15 категорий (Транспорт, Алкоголь, Путешествия, Возврат, Семья, Документы,
    Жилье, Питомцы, Доставка, Фастфуд, Интернет, Кино, Здоровье, Зарплата, Прочее)
  - 30 мест (белорусские магазины и сервисы)

Скрипт ДОПОЛНЯЕТ эти данные, не дублируя их.
"""

import json
import random
import urllib.request
import urllib.parse
import urllib.error
import time
import ssl
from datetime import datetime, timedelta, timezone

# --- Конфигурация ---
BASE_URL = "http://localhost:8080"
KC_URL = "https://auth.storksoft.by/auth/realms/cash-app/protocol/openid-connect/token"
KC_CLIENT_ID = "frontend"

SEED_EMAIL = "ivanova.anna@cashapp.test"
SEED_USERNAME = "anna.ivanova"
SEED_PASSWORD = "AnnaPass2024!"
SEED_FIRST = "Анна"
SEED_LAST = "Иванова"

TOTAL_OPERATIONS = 10_000
BULK_BATCH_SIZE = 500
TOKEN_REFRESH_INTERVAL = 180

ssl_ctx = ssl.create_default_context()
ssl_ctx.check_hostname = False
ssl_ctx.verify_mode = ssl.CERT_NONE


# --- Известные иконки из миграции V14 ---
ICON_IDS = {
    "автомобиль":       "550e8400-e29b-41d4-a716-446655440001",
    "алкоголь":         "550e8400-e29b-41d4-a716-446655440002",
    "билеты":           "550e8400-e29b-41d4-a716-446655440003",
    "возврат":          "550e8400-e29b-41d4-a716-446655440004",
    "половинка":        "550e8400-e29b-41d4-a716-446655440005",
    "документы":        "550e8400-e29b-41d4-a716-446655440006",
    "дом":              "550e8400-e29b-41d4-a716-446655440007",
    "животные":         "550e8400-e29b-41d4-a716-446655440008",
    "доставка":         "550e8400-e29b-41d4-a716-446655440009",
    "забегаловки":      "550e8400-e29b-41d4-a716-446655440010",
    "интернет":         "550e8400-e29b-41d4-a716-446655440011",
    "кино":             "550e8400-e29b-41d4-a716-446655440012",
    "компания":         "550e8400-e29b-41d4-a716-446655440013",
    "мебель":           "550e8400-e29b-41d4-a716-446655440014",
    "настройки":        "550e8400-e29b-41d4-a716-446655440015",
    "еда":              "550e8400-e29b-41d4-a716-446655440016",
    "обслуживание":     "550e8400-e29b-41d4-a716-446655440017",
    "обучение":         "550e8400-e29b-41d4-a716-446655440018",
    "отпуск":           "550e8400-e29b-41d4-a716-446655440019",
    "повышение":        "550e8400-e29b-41d4-a716-446655440020",
    "подарок":          "550e8400-e29b-41d4-a716-446655440021",
    "продукты":         "550e8400-e29b-41d4-a716-446655440022",
    "развитие":         "550e8400-e29b-41d4-a716-446655440023",
    "расслабляться":    "550e8400-e29b-41d4-a716-446655440024",
    "семья":            "550e8400-e29b-41d4-a716-446655440025",
    "здоровье":         "550e8400-e29b-41d4-a716-446655440026",
    "спорт":            "550e8400-e29b-41d4-a716-446655440027",
    "скидка":           "550e8400-e29b-41d4-a716-446655440028",
    "склад":            "550e8400-e29b-41d4-a716-446655440029",
    "сладости":         "550e8400-e29b-41d4-a716-446655440030",
    "смартфон":         "550e8400-e29b-41d4-a716-446655440031",
    "телефон":          "550e8400-e29b-41d4-a716-446655440032",
    "финансы":          "550e8400-e29b-41d4-a716-446655440033",
    "футболка":         "550e8400-e29b-41d4-a716-446655440034",
    "цветы":            "550e8400-e29b-41d4-a716-446655440035",
    "выпускник":        "550e8400-e29b-41d4-a716-446655440036",
    "электроника":      "550e8400-e29b-41d4-a716-446655440037",
}


# --- HTTP-утилиты ---
class TokenManager:
    def __init__(self):
        self._token = None
        self._obtained_at = 0

    def get(self):
        now = time.time()
        if self._token is None or (now - self._obtained_at) > TOKEN_REFRESH_INTERVAL:
            self._token = _get_token_raw(SEED_EMAIL, SEED_PASSWORD)
            self._obtained_at = now
        return self._token


token_mgr = TokenManager()


def _get_token_raw(email, password):
    data = urllib.parse.urlencode({
        "grant_type": "password",
        "client_id": KC_CLIENT_ID,
        "username": email,
        "password": password,
    }).encode()
    req = urllib.request.Request(KC_URL, data=data)
    req.add_header("Content-Type", "application/x-www-form-urlencoded")
    resp = urllib.request.urlopen(req, context=ssl_ctx)
    return json.loads(resp.read().decode())["access_token"]


def api(method, path, body=None, token=None, public=False):
    url = BASE_URL + path
    data = json.dumps(body).encode("utf-8") if body is not None else None
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token and not public:
        req.add_header("Authorization", "Bearer " + token)
    try:
        resp = urllib.request.urlopen(req)
        raw = resp.read().decode("utf-8")
        return json.loads(raw) if raw.strip() else None
    except urllib.error.HTTPError as e:
        err = e.read().decode("utf-8")
        if e.code == 400 and "already exists" in err.lower():
            return "EXISTS"
        if e.code == 409:
            return "EXISTS"
        print("  ОШИБКА %d %s: %s" % (e.code, path, err[:300]))
        raise


# ============================================================
# ДОПОЛНИТЕЛЬНЫЕ данные (поверх того, что создаёт триггер)
# ============================================================

# Дополнительные счета (триггер уже создал «Наличные BYN»)
EXTRA_ACCOUNT_DEFS = [
    {"name": "Зарплатная карта",    "type": "CARD",         "balance": "4850.00",  "default": True,  "curr": "BYN"},
    {"name": "Кредитная карта",     "type": "CREDIT",       "balance": "-2300.00", "creditLimit": "10000.00", "curr": "BYN"},
    {"name": "Накопительный вклад", "type": "DEPOSIT",      "balance": "25000.00", "savings": True,  "curr": "BYN"},
    {"name": "Валютный счёт USD",   "type": "BANK_ACCOUNT", "balance": "1500.00",  "curr": "USD"},
    {"name": "Валютный счёт EUR",   "type": "BANK_ACCOUNT", "balance": "800.00",   "curr": "EUR"},
    {"name": "Подушка безопасности","type": "DEPOSIT",      "balance": "8000.00",  "savings": True,  "curr": "BYN"},
]

# Дополнительные категории (триггер создаёт 15 базовых)
# name -> (forIncome, forOutcome, mandatoryOutcome, icon_key, color_name)
EXTRA_CATEGORY_DEFS = [
    # Доходы
    ("Фриланс",             True,  False, False, "компания",     "Emerald Green"),
    ("Подарки (доход)",     True,  False, False, "подарок",      "Turquoise"),
    ("Кэшбэк",             True,  False, False, "скидка",       "Emerald Green"),
    ("Дивиденды",           True,  False, False, "финансы",      "Midnight Navy"),
    ("Продажа вещей",       True,  False, False, "склад",        "Sand Yellow"),
    ("Проценты по вкладу",  True,  False, False, "повышение",    "Emerald Green"),
    ("Аванс",               True,  False, False, "повышение",    "Emerald Green"),
    # Расходы
    ("Продукты",            False, True,  True,  "продукты",     "Emerald Green"),
    ("Коммунальные услуги", False, True,  True,  "обслуживание", "Soft Mint"),
    ("Связь",               False, True,  True,  "телефон",      "Sky Blue"),
    ("Рестораны и кафе",    False, True,  False, "еда",          "Amber Orange"),
    ("Одежда и обувь",      False, True,  False, "футболка",     "Rose Pink"),
    ("Красота и уход",      False, True,  False, "цветы",        "Rose Pink"),
    ("Спорт и фитнес",     False, True,  False, "спорт",        "Deep Blue"),
    ("Образование",         False, True,  False, "выпускник",    "Deep Blue"),
    ("Бытовая техника",     False, True,  False, "электроника",  "Graphite"),
    ("Подписки и сервисы",  False, True,  False, "смартфон",     "Amethyst Purple"),
    ("Подарки (расход)",    False, True,  False, "подарок",      "Turquoise"),
    ("Такси",               False, True,  False, "автомобиль",   "Sand Yellow"),
    ("Бензин и авто",       False, True,  False, "автомобиль",   "Warm Brown"),
    ("Ремонт и дом",        False, True,  False, "мебель",       "Warm Brown"),
    ("Хобби",               False, True,  False, "расслабляться","Amethyst Purple"),
    ("Сладости и выпечка",  False, True,  False, "сладости",     "Amber Orange"),
    ("Лекарства",           False, True,  False, "здоровье",     "Light Coral"),
    # Долги
    ("Долг (дал в долг)",   False, True,  False, "финансы",      "Vivid Red"),
    ("Долг (взял в долг)",  True,  False, False, "финансы",      "Vivid Red"),
    ("Возврат долга (мне)", True,  False, False, "возврат",      "Emerald Green"),
    ("Возврат долга (мой)", False, True,  False, "возврат",      "Vivid Red"),
    # Переводы
    ("Переводы",            True,  True,  False, "финансы",      "Deep Blue"),
]

# Дополнительные места (триггер уже привязывает 30 белорусских)
EXTRA_PLACE_DEFS = [
    "Пятёрочка", "Магнит", "Лента", "АШАН", "Перекрёсток", "ВкусВилл", "Дикси",
    "Яндекс Маркет", "AliExpress", "СберМегаМаркет",
    "Макдоналдс", "Шоколадница", "Кофехауз", "Якитория", "Теремок", "Му-Му",
    "Убер", "РЖД", "Минский вокзал",
    "Газпромнефть", "Роснефть", "Shell",
    "Zara", "H&M", "Uniqlo", "Gloria Jeans", "Спортмастер",
    "DNS", "М.Видео", "Эльдорадо", "Ситилинк",
    "Аптека Ригла", "Аптека 36.6",
    "World Class", "Фитнес-клуб", "Парикмахерская", "Барбершоп",
    "Кинотеатр", "Театр", "Боулинг", "Караоке",
    "Почта России", "Сбербанк", "Тинькофф", "Альфа-Банк",
    "Университет", "Автосервис", "Химчистка", "Зоомагазин",
    "Fix Price", "Каруселька", "Галамарт",
]


# --- Описания операций по категории ---
OPERATION_DESCRIPTIONS = {
    # Дефолтные категории из триггера
    "Транспорт":           ["Проездной на метро", "Автобус", "Маршрутка", "Электричка", "Проезд на работу"],
    "Алкоголь":            ["Вино к ужину", "Пиво с друзьями", "Шампанское на праздник", "Коньяк в подарок"],
    "Путешествия":         ["Авиабилеты", "Гостиница", "Экскурсия", "Виза", "Страховка для поездки"],
    "Возврат":             ["Возврат за товар", "Возврат переплаты", "Компенсация"],
    "Семья":               ["Детский сад", "Игрушки детям", "Школьные принадлежности", "Семейный ужин"],
    "Документы":           ["Нотариус", "Справка", "Госпошлина", "Оформление документов"],
    "Жилье":               ["Аренда квартиры", "Оплата аренды за месяц", "Ипотека"],
    "Питомцы":             ["Корм для кота", "Ветеринар", "Игрушка для собаки", "Наполнитель для лотка"],
    "Доставка":            ["Доставка еды", "Доставка из магазина", "Курьер", "Почтовая посылка"],
    "Фастфуд":             ["Бургер", "Картошка фри", "Пицца навынос", "Хот-дог", "Шаурма"],
    "Интернет":            ["Домашний интернет", "Оплата Wi-Fi", "VPN подписка"],
    "Кино":                ["Билеты в кино", "Попкорн в кинотеатре", "Фильм онлайн"],
    "Здоровье":            ["Приём врача", "Анализы", "Стоматолог", "УЗИ", "Осмотр"],
    "Зарплата":            ["Зарплата за месяц", "Основная зарплата", "Перечисление зарплаты"],
    "Прочее":              ["Разные расходы", "Мелкие покупки", "Непредвиденные траты", "Прочий доход"],
    # Дополнительные категории
    "Фриланс":             ["Оплата за проект", "Фриланс-заказ", "Доход от подработки", "Выполненный заказ"],
    "Подарки (доход)":     ["Подарок от родителей", "Денежный подарок", "На день рождения"],
    "Кэшбэк":             ["Кэшбэк за покупки", "Возврат кэшбэка", "Бонусы по карте"],
    "Дивиденды":           ["Дивиденды по акциям", "Доход от инвестиций", "Купонный доход"],
    "Продажа вещей":       ["Продажа на Авито", "Продал старый телефон", "Продажа мебели"],
    "Проценты по вкладу":  ["Начисление процентов", "Проценты по депозиту"],
    "Аванс":               ["Аванс", "Аванс за первую половину месяца"],
    "Продукты":            ["Покупка продуктов", "Еженедельная закупка", "Молоко и хлеб", "Фрукты и овощи", "Мясо и рыба", "Продукты на неделю"],
    "Коммунальные услуги": ["Оплата ЖКХ", "Электричество", "Водоснабжение", "Газ", "Отопление", "Вывоз мусора"],
    "Связь":               ["Мобильная связь", "Оплата телефона", "Пополнение баланса"],
    "Рестораны и кафе":    ["Обед в кафе", "Ужин в ресторане", "Кофе с собой", "Бизнес-ланч", "Завтрак в кафе"],
    "Одежда и обувь":      ["Новая куртка", "Джинсы", "Кроссовки", "Зимняя обувь", "Рубашка", "Платье"],
    "Красота и уход":      ["Стрижка", "Маникюр", "Косметика", "Шампунь и бальзам", "Крем для лица"],
    "Спорт и фитнес":     ["Абонемент в зал", "Бассейн", "Йога", "Спортивная форма", "Протеин"],
    "Образование":         ["Курсы программирования", "Учебник", "Онлайн-курс", "Репетитор", "Вебинар"],
    "Бытовая техника":     ["Чайник", "Пылесос", "Блендер", "Утюг", "Микроволновка"],
    "Подписки и сервисы":  ["Netflix", "Spotify", "Яндекс Плюс", "YouTube Premium", "Кинопоиск"],
    "Подарки (расход)":    ["Подарок маме", "Подарок другу", "Цветы", "Торт на праздник"],
    "Такси":               ["Такси до работы", "Такси домой", "Такси в аэропорт", "Поездка на такси"],
    "Бензин и авто":       ["Заправка", "Мойка машины", "ТО автомобиля", "Страховка авто", "Шиномонтаж"],
    "Ремонт и дом":        ["Краска для стен", "Лампочки", "Сантехник", "Мебель", "Шторы"],
    "Хобби":               ["Книга", "Пазл", "Краски и кисти", "Нитки для вязания", "Конструктор Lego"],
    "Сладости и выпечка":  ["Торт", "Пирожные", "Конфеты", "Печенье", "Круассаны"],
    "Лекарства":           ["Лекарства", "Витамины", "В аптеке", "Медикаменты"],
    "Долг (дал в долг)":   ["Дал в долг Саше", "Одолжил Максиму", "Дал в долг коллеге", "Одолжил подруге", "Дал в долг соседу"],
    "Долг (взял в долг)":  ["Взял в долг у Кати", "Занял у друга", "Взял в долг у родителей", "Занял у коллеги"],
    "Возврат долга (мне)": ["Саша вернул долг", "Максим отдал долг", "Коллега вернул деньги", "Подруга вернула"],
    "Возврат долга (мой)": ["Вернул долг Кате", "Отдал долг другу", "Вернул родителям", "Отдал долг коллеге"],
    "Переводы":            ["Перевод между счетами", "Пополнение вклада", "Снятие со вклада"],
}

# Привязка категорий к местам
CATEGORY_PLACE_MAP = {
    "Продукты":            ["Евроопт", "Корона", "Санта", "Белмаркет", "Соседи", "Гиппо", "Пятёрочка", "Магнит", "Лента", "АШАН", "Перекрёсток", "ВкусВилл", "Дикси"],
    "Фастфуд":             ["Burger King", "KFC", "Mak.by", "Додо Пицца", "Макдоналдс"],
    "Рестораны и кафе":    ["Шоколадница", "Кофехауз", "Якитория", "Теремок", "Му-Му", "Столовая", "Булочки"],
    "Алкоголь":            ["Евроопт", "Корона", "Гиппо"],
    "Транспорт":           ["Минский Метрополитен", "РЖД"],
    "Такси":               ["Яндекс Go", "Убер"],
    "Бензин и авто":       ["Белоруснефть", "А-100", "Лукойл", "Газпромнефть", "Роснефть", "Shell", "Автосервис"],
    "Одежда и обувь":      ["Zara", "H&M", "Uniqlo", "Gloria Jeans", "Спортмастер", "Wildberries", "Ozon"],
    "Бытовая техника":     ["DNS", "М.Видео", "Эльдорадо", "Ситилинк", "21vek.by"],
    "Лекарства":           ["Планета Здоровья", "Остров здоровья", "Аптека Групп", "Аптека Ригла", "Аптека 36.6"],
    "Здоровье":            ["Планета Здоровья", "Остров здоровья", "Аптека Групп"],
    "Спорт и фитнес":     ["World Class", "Фитнес-клуб", "Спортмастер"],
    "Красота и уход":      ["Мила", "Остров чистоты", "Парикмахерская", "Барбершоп", "Wildberries"],
    "Кино":                ["Кинотеатр"],
    "Путешествия":         ["РЖД", "Минский вокзал"],
    "Связь":               ["МТС", "А1", "Life:)", "Белтелеком"],
    "Интернет":            ["Белтелеком", "А1", "МТС"],
    "Доставка":            ["Е-доставка", "Wildberries", "Ozon"],
    "Питомцы":             ["Зоомагазин"],
    "Образование":         ["Университет"],
    "Подписки и сервисы":  ["Wildberries", "Ozon"],
    "Сладости и выпечка":  ["Булочки", "Евроопт", "Корона"],
    "Домашние животные":   ["Зоомагазин"],
}

# Диапазоны сумм по категориям
AMOUNT_RANGES = {
    "Зарплата":            (2500, 5500),
    "Аванс":               (1000, 2500),
    "Фриланс":             (300, 3000),
    "Подарки (доход)":     (50, 1000),
    "Кэшбэк":             (2, 100),
    "Дивиденды":           (200, 2000),
    "Возврат":             (10, 500),
    "Продажа вещей":       (30, 1500),
    "Проценты по вкладу":  (5, 200),
    "Продукты":            (10, 300),
    "Жилье":               (800, 2000),
    "Коммунальные услуги": (50, 300),
    "Связь":               (10, 60),
    "Транспорт":           (2, 100),
    "Лекарства":           (5, 300),
    "Рестораны и кафе":    (10, 200),
    "Алкоголь":            (5, 150),
    "Фастфуд":             (5, 60),
    "Кино":                (10, 80),
    "Развлечения":         (15, 300),
    "Одежда и обувь":      (30, 800),
    "Красота и уход":      (15, 250),
    "Спорт и фитнес":     (30, 300),
    "Образование":         (30, 1200),
    "Бытовая техника":     (50, 2000),
    "Подписки и сервисы":  (5, 50),
    "Путешествия":         (300, 5000),
    "Подарки (расход)":    (30, 600),
    "Такси":               (5, 80),
    "Бензин и авто":       (30, 500),
    "Ремонт и дом":        (20, 1200),
    "Питомцы":             (10, 300),
    "Хобби":               (10, 300),
    "Семья":               (20, 400),
    "Документы":           (10, 200),
    "Доставка":            (5, 80),
    "Интернет":            (15, 50),
    "Здоровье":            (20, 500),
    "Сладости и выпечка":  (3, 50),
    "Прочее":              (5, 200),
    "Переводы":            (50, 2000),
    "Долг (дал в долг)":   (50, 1500),
    "Долг (взял в долг)":  (50, 1500),
    "Возврат долга (мне)": (50, 1000),
    "Возврат долга (мой)": (50, 1000),
}


# ============================================================
# Шаги выполнения
# ============================================================

def register_user():
    print("[1/7] Регистрация пользователя %s..." % SEED_EMAIL)
    result = api("POST", "/api/v1/users/register", {
        "email": SEED_EMAIL,
        "username": SEED_USERNAME,
        "password": SEED_PASSWORD,
        "firstName": SEED_FIRST,
        "lastName": SEED_LAST,
    }, public=True)
    if result == "EXISTS":
        print("  Пользователь уже существует, продолжаем...")
    else:
        print("  Пользователь создан: %s" % (result.get("id", "?") if result else "ок"))


def fetch_config(token):
    print("[2/7] Загрузка конфигурации...")
    currencies = api("GET", "/api/v1/configuration/currencies", token=token)
    banks = api("GET", "/api/v1/configuration/banks", token=token)
    colors = api("GET", "/api/v1/configuration/colors", token=token)
    icons = api("GET", "/api/v1/configuration/icons", token=token)
    print("  Валюты: %d, Банки: %d, Цвета: %d, Иконки: %d" % (
        len(currencies), len(banks), len(colors), len(icons)))
    return currencies, banks, colors, icons


def create_extra_accounts(token, currencies, banks):
    print("[3/7] Создание дополнительных счетов (%d)..." % len(EXTRA_ACCOUNT_DEFS))
    currency_map = {c["id"]: c for c in currencies}
    selected_banks = banks[:5] if banks else []
    created = 0

    for i, acct in enumerate(EXTRA_ACCOUNT_DEFS):
        curr_id = acct.get("curr", "BYN")
        curr = currency_map.get(curr_id, currencies[0])

        bank_ref = None
        if acct["type"] in ("BANK_ACCOUNT", "CARD", "CREDIT") and selected_banks:
            bank_ref = {"id": selected_banks[i % len(selected_banks)]["id"]}

        payload = {
            "name": acct["name"],
            "type": acct["type"],
            "currency": {"id": curr["id"]},
            "currentBalance": acct["balance"],
            "creditLimit": acct.get("creditLimit"),
            "includeInTotalBalance": True,
            "defaultAccount": acct.get("default", False),
            "bank": bank_ref,
            "savingsAccount": acct.get("savings", False),
            "archiveAccount": False,
        }
        result = api("POST", "/api/v1/accounts", payload, token=token)
        if result and result != "EXISTS":
            created += 1
            print("  + %s (%s)" % (acct["name"], curr_id))

    print("  Создано: %d" % created)


def create_extra_categories(token, existing_categories):
    existing_names = {c.get("name", "") for c in existing_categories}
    to_create = [c for c in EXTRA_CATEGORY_DEFS if c[0] not in existing_names]
    print("[4/7] Создание дополнительных категорий (%d из %d, %d уже есть)..." % (
        len(to_create), len(EXTRA_CATEGORY_DEFS), len(EXTRA_CATEGORY_DEFS) - len(to_create)))

    created = 0
    for name, fi, fo, mo, icon_key, color_name in to_create:
        icon_id = ICON_IDS.get(icon_key)
        if not icon_id:
            print("  ! Иконка '%s' не найдена для '%s', пропуск" % (icon_key, name))
            continue
        payload = {
            "name": name,
            "forIncome": fi,
            "forOutcome": fo,
            "mandatoryOutcome": mo,
            "icon": {"id": icon_id},
            "color": {"name": color_name},
        }
        result = api("POST", "/api/v1/categories", payload, token=token)
        if result and result != "EXISTS":
            created += 1
            print("  + %s" % name)

    print("  Создано: %d" % created)


def create_extra_places(token, existing_places):
    existing_descs = {p.get("description", "") for p in existing_places}
    to_create = [p for p in EXTRA_PLACE_DEFS if p not in existing_descs]
    print("[5/7] Создание дополнительных мест (%d из %d, %d уже есть)..." % (
        len(to_create), len(EXTRA_PLACE_DEFS), len(EXTRA_PLACE_DEFS) - len(to_create)))

    created = 0
    for desc in to_create:
        result = api("POST", "/api/v1/places", {"description": desc}, token=token)
        if result and result != "EXISTS":
            created += 1

    print("  Создано: %d" % created)


# ============================================================
# Генерация операций
# ============================================================

def build_place_index(places):
    return {p.get("description", ""): p.get("id") for p in places}


def pick_place(cat_name, place_index, all_places):
    mapped = CATEGORY_PLACE_MAP.get(cat_name, [])
    candidates = [place_index[n] for n in mapped if n in place_index]
    if candidates:
        return {"id": random.choice(candidates)}
    if random.random() < 0.25 and all_places:
        return {"id": random.choice(all_places).get("id")}
    return None


def generate_operations(accounts, categories, places):
    NUM_INCOME = 100
    remaining = TOTAL_OPERATIONS - NUM_INCOME
    NUM_OUTCOME = int(remaining * 0.80)
    NUM_TRANSFER = int(remaining * 0.15)
    NUM_DEBT = remaining - NUM_OUTCOME - NUM_TRANSFER

    print("[6/7] Генерация %d операций..." % TOTAL_OPERATIONS)
    print("  Доходы: %d, Расходы: %d, Переводы: %d, Долги (OWN): %d" % (
        NUM_INCOME, NUM_OUTCOME, NUM_TRANSFER, NUM_DEBT))

    cat_by_name = {c.get("name", ""): c for c in categories}

    debt_cat_names = {"Долг (дал в долг)", "Долг (взял в долг)", "Возврат долга (мне)", "Возврат долга (мой)"}
    transfer_cat_name = "Переводы"

    income_cats = [c for c in categories
                   if c.get("forIncome") and not c.get("forOutcome")
                   and c.get("name", "") not in debt_cat_names]
    outcome_cats = [c for c in categories
                    if c.get("forOutcome") and not c.get("forIncome")
                    and c.get("name", "") not in debt_cat_names]
    transfer_cats = [cat_by_name[transfer_cat_name]] if transfer_cat_name in cat_by_name else [c for c in categories if c.get("forIncome") and c.get("forOutcome")]
    debt_cats = [cat_by_name[n] for n in debt_cat_names if n in cat_by_name]

    if not income_cats:
        income_cats = categories[:3]
    if not outcome_cats:
        outcome_cats = categories[3:]
    if not transfer_cats:
        transfer_cats = categories[:1]
    if not debt_cats:
        debt_cats = income_cats[:1]

    place_index = build_place_index(places)

    main_accounts = [a for a in accounts if not a.get("savingsAccount")]
    if not main_accounts:
        main_accounts = accounts
    savings_accounts = [a for a in accounts if a.get("savingsAccount")]

    now = datetime(2026, 3, 31, tzinfo=timezone.utc)
    start_date = now - timedelta(days=730)

    def rnd_date():
        d = start_date + timedelta(
            days=random.uniform(0, 730),
            hours=random.randint(7, 22),
            minutes=random.randint(0, 59),
        )
        return d.strftime("%Y-%m-%dT%H:%M:%S.000Z")

    ops = []

    # ДОХОДЫ
    for _ in range(NUM_INCOME):
        cat = random.choice(income_cats)
        cn = cat.get("name", "")
        acct = random.choice(main_accounts)
        lo, hi = AMOUNT_RANGES.get(cn, (500, 5000))
        ops.append({
            "category": {"id": cat["id"]},
            "accountIncome": {"id": acct["id"]},
            "accountOutcome": None,
            "operationType": "INCOME",
            "operationDate": rnd_date(),
            "description": random.choice(OPERATION_DESCRIPTIONS.get(cn, ["Доход"])),
            "place": pick_place(cn, place_index, places),
            "income": "%.2f" % round(random.uniform(lo, hi), 2),
            "outcome": None,
        })

    # РАСХОДЫ
    for _ in range(NUM_OUTCOME):
        cat = random.choice(outcome_cats)
        cn = cat.get("name", "")
        acct = random.choice(main_accounts)
        lo, hi = AMOUNT_RANGES.get(cn, (10, 300))
        ops.append({
            "category": {"id": cat["id"]},
            "accountOutcome": {"id": acct["id"]},
            "accountIncome": None,
            "operationType": "OUTCOME",
            "operationDate": rnd_date(),
            "description": random.choice(OPERATION_DESCRIPTIONS.get(cn, ["Покупка"])),
            "place": pick_place(cn, place_index, places),
            "income": None,
            "outcome": "%.2f" % round(random.uniform(lo, hi), 2),
        })

    # ПЕРЕВОДЫ
    for _ in range(NUM_TRANSFER):
        if len(accounts) < 2:
            continue
        cat = random.choice(transfer_cats)
        cn = cat.get("name", "")
        if savings_accounts and random.random() < 0.5:
            fr = random.choice(main_accounts)
            to = random.choice(savings_accounts)
        else:
            fr, to = random.sample(accounts, 2)
        lo, hi = AMOUNT_RANGES.get(cn, (50, 2000))
        amt = "%.2f" % round(random.uniform(lo, hi), 2)
        ops.append({
            "category": {"id": cat["id"]},
            "accountOutcome": {"id": fr["id"]},
            "accountIncome": {"id": to["id"]},
            "operationType": "TRANSFER",
            "operationDate": rnd_date(),
            "description": random.choice(OPERATION_DESCRIPTIONS.get(cn, ["Перевод"])),
            "place": None,
            "income": amt,
            "outcome": amt,
        })

    # ДОЛГИ (OWN)
    for _ in range(NUM_DEBT):
        cat = random.choice(debt_cats)
        cn = cat.get("name", "")
        lo, hi = AMOUNT_RANGES.get(cn, (50, 1500))
        amt = "%.2f" % round(random.uniform(lo, hi), 2)
        acct = random.choice(main_accounts)

        if cn in ("Долг (взял в долг)", "Возврат долга (мне)"):
            ops.append({
                "category": {"id": cat["id"]},
                "accountIncome": {"id": acct["id"]},
                "accountOutcome": None,
                "operationType": "OWN",
                "operationDate": rnd_date(),
                "description": random.choice(OPERATION_DESCRIPTIONS.get(cn, ["Долг"])),
                "place": None,
                "income": amt,
                "outcome": None,
            })
        else:
            ops.append({
                "category": {"id": cat["id"]},
                "accountOutcome": {"id": acct["id"]},
                "accountIncome": None,
                "operationType": "OWN",
                "operationDate": rnd_date(),
                "description": random.choice(OPERATION_DESCRIPTIONS.get(cn, ["Долг"])),
                "place": None,
                "income": None,
                "outcome": amt,
            })

    random.shuffle(ops)
    return ops


def send_operations(operations):
    print("[7/7] Отправка %d операций пачками по %d..." % (len(operations), BULK_BATCH_SIZE))
    total_created = 0
    total_batches = (len(operations) + BULK_BATCH_SIZE - 1) // BULK_BATCH_SIZE

    for batch_num, start in enumerate(range(0, len(operations), BULK_BATCH_SIZE), 1):
        batch = operations[start:start + BULK_BATCH_SIZE]
        token = token_mgr.get()
        try:
            result = api("POST", "/api/v1/operations/bulk", batch, token=token)
            if result and isinstance(result, list):
                total_created += len(result)
            elif result:
                total_created += len(batch)
            print("  [%d/%d] +%d (всего: %d)" % (batch_num, total_batches, len(batch), total_created))
        except Exception as e:
            print("  [%d/%d] ОШИБКА: %s — пробуем по одной..." % (batch_num, total_batches, str(e)[:200]))
            token = token_mgr.get()
            for op in batch:
                try:
                    api("POST", "/api/v1/operations", op, token=token)
                    total_created += 1
                except Exception:
                    pass

    print("  Всего создано операций: %d" % total_created)


# ============================================================
# main
# ============================================================

def main():
    print("=" * 58)
    print("  CashApp — Заполнение тестовыми данными")
    print("  Пользователь: %s %s (%s)" % (SEED_FIRST, SEED_LAST, SEED_EMAIL))
    print("=" * 58)
    print()

    register_user()

    print("  Получение токена...")
    token = token_mgr.get()
    print("  Токен получен!\n")

    currencies, banks, colors, icons = fetch_config(token)

    create_extra_accounts(token, currencies, banks)

    # Получаем то, что триггер уже создал
    existing_cats = api("GET", "/api/v1/categories", token=token) or []
    existing_places = api("GET", "/api/v1/places/search?search=", token=token) or []
    print("  Уже есть: %d категорий, %d мест" % (len(existing_cats), len(existing_places)))

    create_extra_categories(token, existing_cats)
    create_extra_places(token, existing_places)

    # Перечитываем все данные
    print("\nПерезагрузка данных с сервера...")
    token = token_mgr.get()
    all_accounts = api("GET", "/api/v1/accounts", token=token) or []
    all_categories = api("GET", "/api/v1/categories", token=token) or []
    all_places = api("GET", "/api/v1/places/search?search=", token=token) or []

    print("  Итого: %d счетов, %d категорий, %d мест\n" % (
        len(all_accounts), len(all_categories), len(all_places)))

    if not all_accounts or not all_categories:
        print("ОШИБКА: нет счетов или категорий!")
        return

    operations = generate_operations(all_accounts, all_categories, all_places)
    send_operations(operations)

    print()
    print("=" * 58)
    print("  ГОТОВО!")
    print("  Логин: %s / %s" % (SEED_EMAIL, SEED_PASSWORD))
    print("=" * 58)


if __name__ == "__main__":
    main()