package com.monolith.f35b.client.os;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** The list of programs, in the order of the desk. */
public final class Apps {
    public record Entry(String id, String ru, String en, Supplier<App> make) { }
    public static final Map<String, Entry> ALL = new LinkedHashMap<>();
    /** These need a desk with a system unit beside it: the pocket computer does not show them. */
    public static final java.util.Set<String> DESK = java.util.Set.of("dispatch", "radar", "devices");
    /** What this man sees: the window for the soldiers belongs to whoever commands the server. */
    static java.util.List<Entry> seen(boolean desk) { java.util.List<Entry> l = new java.util.ArrayList<>(); for (Entry e : ALL.values()) if ((desk || !DESK.contains(e.id)) && (Os.boss || !e.id.equals("npc")) && !e.id.equals("case")) l.add(e); return l; }
    private static void add(String id, String ru, String en, Supplier<App> m) { ALL.put(id, new Entry(id, ru, en, m)); }
    static void init() {
        add("map", "Карта", "Map", AppsNet.Chart::new); add("chat", "Чат", "Chat", AppsNet.Chat::new); add("front", "Фронт", "Front", AppsWar.Front::new); add("nation", "Страна", "Country", AppsWar.Country::new); add("market", "Биржа", "Market", AppsWar.Trade::new); add("season", "Цитадель", "Citadel", AppSeason::new); add("jobs", "Задания", "Contracts", AppsWar.Tasks::new); add("kits", "Киты", "Kits", AppsWar.Kits::new); add("duty", "Дежурный", "Duty officer", AppsWar.Officer::new);
        add("link", "Связь", "Link", AppLink::new); add("handset", "Рация", "Walkie-talkie", AppRadio::new); add("voice", "Голос", "Voice", AppVoice::new); add("armour", "Броня", "Armour", AppGear::new); add("style", "Стиль", "Style", AppStyle::new); add("skin", "Скин", "Skin", AppSkin::new); add("radio", "Радио", "Radio", AppsMedia.Radio::new); add("tv", "ТВ", "TV", AppsMedia.Tv::new);
        add("media", "Медиа", "Media", AppsMedia.Player::new); add("photo", "Камера", "Camera", AppsMedia.Photo::new); add("fleet", "Техника", "Vehicles", AppsNet.Fleet::new); add("trophies", "Трофеи", "Trophies", AppsDuel.Hangar::new); add("arena", "Арена", "Arena", AppsDuel.Arena::new); add("cams", "Наблюдение", "Cameras", AppsNet.Cams::new);
        add("strike", "Удар", "Strike", AppsStrike.Strike::new); add("case", "Командный кейс", "Command case", AppsCase.Case::new); add("space", "Космос", "Space", AppSpace::new); add("story", "Сюжет", "Story", AppStory::new); add("ops", "Операции", "Operations", AppOps::new); add("auction", "Аукцион", "Auction", AppAuction::new); add("race", "Гонки", "Races", AppRace::new); add("show", "Авиашоу", "Air show", AppShow::new); add("doors", "Двери", "Doors", AppsNet.Doors::new);
        add("call", "Вызов", "Call", AppsTech.Call::new); add("dispatch", "Диспетчер", "Dispatcher", AppsTech.Dispatcher::new); add("radar", "Радар", "Radar", AppsTech.Scope::new); add("devices", "Устройства", "Devices", AppsTech.Devices::new);
        add("catalog", "Справочник", "Catalogue", AppsTools.Catalog::new); add("news", "Новости", "News", AppsNet.News::new); add("weather", "Погода", "Weather", AppsNet.Weather::new); add("body", "Тело", "Body", AppsLife.Health::new); add("notes", "Заметки", "Notes", AppsTools.Notes::new);
        add("calc", "Калькулятор", "Calculator", AppsTools.Calc::new); add("mines", "Сапёр", "Mines", AppsGames.Mines::new); add("snake", "Змейка", "Snake", AppsGames.Snake::new); add("twos", "2048", "2048", AppsGames.Twos::new);
        add("term", "Терминал", "Terminal", AppsTools.Term::new); add("settings", "Настройки", "Settings", AppsTools.Settings::new); add("npc", "НПС", "Soldiers", AppNpc::new);
    }
    public static String name(String id) { Entry e = ALL.get(id); return e == null ? id : Os.L(e.ru, e.en); }
    static App make(String id) { App a = ALL.get(id).make.get(); a.id = id; return a; }
    private Apps() { }
}
