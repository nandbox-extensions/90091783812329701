package com.nandbox.extension;

import com.nandbox.bots.api.Nandbox;
import com.nandbox.bots.api.NandboxClient;
import com.nandbox.bots.api.data.*;
import com.nandbox.bots.api.inmessages.*;
import com.nandbox.bots.api.outmessages.*;
import com.nandbox.bots.api.util.*;
import com.nandbox.bots.api.test.*;
import com.nandbox.extension.ExtensionAdapter;

import java.io.FileInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import net.minidev.json.JSONArray;
import net.minidev.json.JSONObject;

public class ExtensionCustomLogic extends ExtensionAdapter {

    private Nandbox.Api api;

    private static final String STAGE_NONE = "NONE";
    private static final String STAGE_AWAIT_NAME = "AWAIT_NAME";
    private static final String STAGE_AWAIT_MOBILE = "AWAIT_MOBILE";
    private static final String STAGE_AWAIT_EMAIL = "AWAIT_EMAIL";
    private static final String STAGE_AWAIT_SUPPORT_MESSAGE = "AWAIT_SUPPORT_MESSAGE";

    private static final String CMD_BROWSE = "cmd_browse";
    private static final String CMD_MY_BOOKINGS = "cmd_my_bookings";
    private static final String CMD_MEMBERSHIPS = "cmd_memberships";
    private static final String CMD_SUPPORT = "cmd_support";
    private static final String CMD_ABOUT = "cmd_about";
    private static final String CMD_MAIN_MENU = "cmd_main_menu";
    private static final String CMD_BACK = "cmd_back";

    private static final String CMD_CATEGORY = "cat:";
    private static final String CMD_WORKSHOP = "ws:";
    private static final String CMD_BOOK_WORKSHOP = "book:";
    private static final String CMD_SUPPORT_TOPIC = "support_topic:";

    private static final String ABOUT_TEXT = "SkillHub provides practical workshops and professional training in software development, data analysis, artificial intelligence, business, and marketing.";

    private static final Map<String, Workshop> WORKSHOPS = new HashMap<String, Workshop>();
    private static final Map<String, List<String> > CATEGORY_TO_WORKSHOPS = new HashMap<String, List<String> >();
    private static final Map<String, Plan> PLANS = new HashMap<String, Plan>();

    private final Map<String, UserSession> sessions = new HashMap<String, UserSession>();

    static {
        addWorkshop(new Workshop("SD1", "Software Development", "Build Your First Mobile App", "Create a simple cross-platform mobile app and learn the basics of mobile UX and app deployment.", "2026-07-10", "18:00", "3 hours", "Maya Rahman", "Online", new BigDecimal("79"), 18));
        addWorkshop(new Workshop("SD2", "Software Development", "Backend Development with Java", "Build REST APIs with Java, understand layered architecture, and practice clean coding and validation.", "2026-07-14", "17:30", "4 hours", "Omar Hassan", "SkillHub Campus - Room 204", new BigDecimal("129"), 12));
        addWorkshop(new Workshop("SD3", "Software Development", "Modern Angular Development", "Build production-ready Angular apps with components, routing, forms, and best practices.", "2026-07-20", "18:30", "4 hours", "Sarah Chen", "Online", new BigDecimal("119"), 20));

        addWorkshop(new Workshop("DA1", "Data Analysis", "SQL for Data Analysis", "Write analytical SQL queries, use joins, window functions, and build insights from real datasets.", "2026-07-12", "19:00", "3 hours", "Nadia Ali", "Online", new BigDecimal("89"), 25));
        addWorkshop(new Workshop("DA2", "Data Analysis", "Power BI Fundamentals", "Connect, model, and visualize data with Power BI dashboards and best-practice reporting.", "2026-07-18", "18:00", "3.5 hours", "David Miller", "SkillHub Campus - Lab 3", new BigDecimal("99"), 15));

        addWorkshop(new Workshop("AI1", "Artificial Intelligence", "Introduction to Generative AI", "Understand how generative models work, use cases, limitations, and hands-on prompt patterns.", "2026-07-16", "18:00", "3 hours", "Lina Ibrahim", "Online", new BigDecimal("109"), 30));
        addWorkshop(new Workshop("AI2", "Artificial Intelligence", "Building AI Automation Workflows", "Design automation workflows using AI tools, data connectors, and safe operational patterns.", "2026-07-22", "17:00", "4 hours", "Ahmed Youssef", "SkillHub Campus - Room 301", new BigDecimal("149"), 10));
        addWorkshop(new Workshop("AI3", "Artificial Intelligence", "Prompt Engineering Fundamentals", "Learn prompt structures, evaluation, safety, and techniques for consistent high-quality results.", "2026-07-25", "19:00", "2.5 hours", "Julia Santos", "Online", new BigDecimal("79"), 35));

        addPlan(new Plan("M1", "Monthly Learning Pass", "Access to selected online workshops\nValid for one month", "USD", new BigDecimal("29"), 1));
        addPlan(new Plan("A1", "Annual Learning Pass", "Access to selected online workshops\nPriority booking\nValid for twelve months", "USD", new BigDecimal("249"), 12));
    }

    private static void addWorkshop(Workshop w) {
        WORKSHOPS.put(w.id, w);
        List<String> list = (List<String>) CATEGORY_TO_WORKSHOPS.get(w.category);
        if (list == null) {
            list = new ArrayList<String>();
            CATEGORY_TO_WORKSHOPS.put(w.category, list);
        }
        list.add(w.id);
    }

    private static void addPlan(Plan p) {
        PLANS.put(p.id, p);
    }

    public static void main(String[] args) throws Exception {
        String TOKEN = "";
        Properties properties = new Properties();
        FileInputStream input = null;

        try {
            input = new FileInputStream("config.properties");
            properties.load(input);
            TOKEN = properties.getProperty("Token");
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (IOException e) {
                }
            }
        }

        NandboxClient client = NandboxClient.get();
        client.connect(TOKEN, new ExtensionCustomLogic());
    }

    @Override
    public void onConnect(Nandbox.Api api) {
        this.api = api;
    }

    @Override
    public void onReceive(IncomingMessage incomingMsg) {
        if (incomingMsg == null || api == null) {
            return;
        }
        if (incomingMsg.getChat() == null || incomingMsg.getFrom() == null) {
            return;
        }

        String chatId = incomingMsg.getChat().getId();
        String userId = incomingMsg.getFrom().getId();
        String appId = incomingMsg.getAppId();
        Integer chatSettings = incomingMsg.getChatSettings();
        String text = incomingMsg.getText();

        if (chatId == null || userId == null || appId == null) {
            return;
        }

        UserSession session = getOrCreateSession(userId);

        if (text != null) {
            String trimmed = text.trim();
            if (trimmed.length() > 0) {
                if ("/start".equalsIgnoreCase(trimmed) || "start".equalsIgnoreCase(trimmed)) {
                    session.reset();
                    sendMainMenu(chatId, userId, appId, chatSettings);
                    return;
                }
                if (!STAGE_NONE.equals(session.stage)) {
                    handleStageInput(chatId, userId, appId, chatSettings, trimmed, session);
                    return;
                }
                if ("menu".equalsIgnoreCase(trimmed) || "main".equalsIgnoreCase(trimmed)) {
                    sendMainMenu(chatId, userId, appId, chatSettings);
                    return;
                }
                if ("about".equalsIgnoreCase(trimmed)) {
                    sendText(chatId, userId, appId, chatSettings, ABOUT_TEXT, mainMenuKeyboard());
                    return;
                }
            }
        }

        sendMainMenu(chatId, userId, appId, chatSettings);
    }

    @Override
    public void onReceive(JSONObject jsonObject) {
        if (jsonObject == null || api == null) {
            return;
        }

        String method = String.valueOf(jsonObject.get("method"));
        if (!"menuCallback".equals(method)) {
            return;
        }

        Object fromObj = jsonObject.get("from");
        if (!(fromObj instanceof JSONObject)) {
            return;
        }
        JSONObject from = (JSONObject) fromObj;
        String userId = String.valueOf(from.get("id"));

        String appId = String.valueOf(jsonObject.get("app_id"));
        String callback = String.valueOf(jsonObject.get("current_cell_callback"));

        if (userId == null || appId == null || callback == null) {
            return;
        }

        UserSession session = getOrCreateSession(userId);

        if (CMD_MAIN_MENU.equals(callback)) {
            session.reset();
            sendMainMenu(userId, userId, appId, null);
            return;
        }

        if (CMD_BACK.equals(callback)) {
            sendMainMenu(userId, userId, appId, null);
            return;
        }

        if (CMD_ABOUT.equals(callback)) {
            sendText(userId, userId, appId, null, ABOUT_TEXT, mainMenuKeyboard());
            return;
        }

        if (CMD_BROWSE.equals(callback)) {
            sendCategoriesMenu(userId, userId, appId, null);
            return;
        }

        if (callback.startsWith(CMD_CATEGORY)) {
            String category = callback.substring(CMD_CATEGORY.length());
            session.selectedCategory = category;
            sendWorkshopsInCategory(userId, userId, appId, null, category);
            return;
        }

        if (callback.startsWith(CMD_WORKSHOP)) {
            String workshopId = callback.substring(CMD_WORKSHOP.length());
            Workshop w = (Workshop) WORKSHOPS.get(workshopId);
            if (w == null) {
                sendText(userId, userId, appId, null, "Workshop not found. Please try again.", categoriesKeyboard());
                return;
            }
            sendText(userId, userId, appId, null, formatWorkshopDetails(w), workshopDetailsKeyboard(w.id));
            return;
        }

        if (callback.startsWith(CMD_BOOK_WORKSHOP)) {
            String workshopId = callback.substring(CMD_BOOK_WORKSHOP.length());
            Workshop w = (Workshop) WORKSHOPS.get(workshopId);
            if (w == null) {
                sendText(userId, userId, appId, null, "Workshop not found. Please try again.", categoriesKeyboard());
                return;
            }
            if (w.availableSeats <= 0) {
                sendText(userId, userId, appId, null, "No seats are available for this workshop.", workshopDetailsKeyboard(w.id));
                return;
            }
            session.selectedWorkshopId = w.id;
            session.stage = STAGE_AWAIT_NAME;
            sendText(userId, userId, appId, null, "Before we book your first workshop, please tell me your full name.", backAndMainKeyboard());
            return;
        }

        if (CMD_MY_BOOKINGS.equals(callback)) {
            sendText(userId, userId, appId, null, "My Bookings is available in the full version of this bot.", mainMenuKeyboard());
            return;
        }

        if (CMD_MEMBERSHIPS.equals(callback)) {
            sendMembershipPlans(userId, userId, appId, null);
            return;
        }

        if (CMD_SUPPORT.equals(callback)) {
            sendSupportTopics(userId, userId, appId, null);
            return;
        }

        if (callback.startsWith(CMD_SUPPORT_TOPIC)) {
            String topic = callback.substring(CMD_SUPPORT_TOPIC.length());
            session.supportTopic = topic;
            session.stage = STAGE_AWAIT_SUPPORT_MESSAGE;
            sendText(userId, userId, appId, null, "Please write a short message describing your issue.", backAndMainKeyboard());
            return;
        }

        sendMainMenu(userId, userId, appId, null);
    }

    private void handleStageInput(String chatId, String userId, String appId, Integer chatSettings, String text, UserSession session) {
        if (STAGE_AWAIT_NAME.equals(session.stage)) {
            if (text.length() < 3) {
                sendText(chatId, userId, appId, chatSettings, "Please enter your full name (at least 3 characters).", backAndMainKeyboard());
                return;
            }
            session.fullName = text;
            session.stage = STAGE_AWAIT_MOBILE;
            sendText(chatId, userId, appId, chatSettings, "Thanks. Please enter your mobile number.", backAndMainKeyboard());
            return;
        }

        if (STAGE_AWAIT_MOBILE.equals(session.stage)) {
            String normalized = normalizePhone(text);
            if (normalized == null) {
                sendText(chatId, userId, appId, chatSettings, "That mobile number doesn’t look right. Please enter a valid number.", backAndMainKeyboard());
                return;
            }
            session.mobile = normalized;
            session.stage = STAGE_AWAIT_EMAIL;
            sendText(chatId, userId, appId, chatSettings, "Great. Please enter your email address.", backAndMainKeyboard());
            return;
        }

        if (STAGE_AWAIT_EMAIL.equals(session.stage)) {
            if (!isValidEmail(text)) {
                sendText(chatId, userId, appId, chatSettings, "Please enter a valid email address (example: name@domain.com).", backAndMainKeyboard());
                return;
            }
            session.email = text;
            session.stage = STAGE_NONE;
            Workshop w = (Workshop) WORKSHOPS.get(session.selectedWorkshopId);
            if (w == null) {
                sendMainMenu(chatId, userId, appId, chatSettings);
                return;
            }
            String summary = "Booking Summary\n\nWorkshop: " + w.name + "\nDate & time: " + w.date + " " + w.time + "\nLocation: " + w.location + "\nPrice: " + w.price.toPlainString() + " USD\n\nAttendee: " + session.fullName + "\nMobile: " + session.mobile + "\nEmail: " + session.email + "\n\nTo complete booking and payment, please contact support.";
            sendText(chatId, userId, appId, chatSettings, summary, mainMenuKeyboard());
            return;
        }

        if (STAGE_AWAIT_SUPPORT_MESSAGE.equals(session.stage)) {
            if (text.length() < 5) {
                sendText(chatId, userId, appId, chatSettings, "Please write a bit more detail (at least 5 characters).", backAndMainKeyboard());
                return;
            }
            session.stage = STAGE_NONE;
            sendText(chatId, userId, appId, chatSettings, "Thanks. Your request has been received.\n\nTicket number: T-" + Utils.getUniqueId(), mainMenuKeyboard());
            return;
        }

        session.stage = STAGE_NONE;
        sendMainMenu(chatId, userId, appId, chatSettings);
    }

    private void sendMainMenu(String chatId, String userId, String appId, Integer chatSettings) {
        api.sendText(chatId, "Welcome to SkillHub. How can I help you today?", Utils.getUniqueId(), null, userId, new Integer(0), Boolean.FALSE, chatSettings, null, null, mainMenuKeyboard(), appId);
    }

    private void sendCategoriesMenu(String chatId, String userId, String appId, Integer chatSettings) {
        api.sendText(chatId, "Choose a category to browse workshops:", Utils.getUniqueId(), null, userId, new Integer(0), Boolean.FALSE, chatSettings, null, null, categoriesKeyboard(), appId);
    }

    private void sendWorkshopsInCategory(String chatId, String userId, String appId, Integer chatSettings, String category) {
        List<String> ids = (List<String>) CATEGORY_TO_WORKSHOPS.get(category);
        if (ids == null || ids.isEmpty()) {
            sendText(chatId, userId, appId, chatSettings, "No workshops found in this category right now.", categoriesKeyboard());
            return;
        }
        List<String> items = new ArrayList<String>();
        for (int i = 0; i < ids.size(); i++) {
            String id = (String) ids.get(i);
            Workshop w = (Workshop) WORKSHOPS.get(id);
            if (w != null) {
                items.add(CMD_WORKSHOP + id);
                items.add(w.name);
            }
        }
        items.add(CMD_BACK);
        items.add("Back");
        items.add(CMD_MAIN_MENU);
        items.add("Main Menu");
        api.sendText(chatId, "Workshops in \"" + category + "\":", Utils.getUniqueId(), null, userId, new Integer(0), Boolean.FALSE, chatSettings, null, null, toArray(items), appId);
    }

    private void sendMembershipPlans(String chatId, String userId, String appId, Integer chatSettings) {
        api.sendText(chatId, "Membership Plans\n\nMonthly Learning Pass: 29 USD\nAnnual Learning Pass: 249 USD", Utils.getUniqueId(), null, userId, new Integer(0), Boolean.FALSE, chatSettings, null, null, mainMenuKeyboard(), appId);
    }

    private void sendSupportTopics(String chatId, String userId, String appId, Integer chatSettings) {
        api.sendText(chatId, "Contact Support\n\nChoose a topic:", Utils.getUniqueId(), null, userId, new Integer(0), Boolean.FALSE, chatSettings, null, null, supportTopicsKeyboard(), appId);
    }

    private void sendText(String chatId, String userId, String appId, Integer chatSettings, String text, String[] keyboard) {
        api.sendText(chatId, text, Utils.getUniqueId(), null, userId, new Integer(0), Boolean.FALSE, chatSettings, null, null, keyboard, appId);
    }

    private String[] mainMenuKeyboard() {
        return new String[] { CMD_BROWSE, "Browse Workshops", CMD_MY_BOOKINGS, "My Bookings", CMD_MEMBERSHIPS, "Membership Plans", CMD_SUPPORT, "Contact Support", CMD_ABOUT, "About SkillHub" };
    }

    private String[] backAndMainKeyboard() {
        return new String[] { CMD_BACK, "Back", CMD_MAIN_MENU, "Main Menu" };
    }

    private String[] categoriesKeyboard() {
        return new String[] {
                CMD_CATEGORY + "Software Development", "Software Development",
                CMD_CATEGORY + "Data Analysis", "Data Analysis",
                CMD_CATEGORY + "Artificial Intelligence", "Artificial Intelligence",
                CMD_CATEGORY + "Business and Marketing", "Business and Marketing",
                CMD_MAIN_MENU, "Main Menu"
        };
    }

    private String[] workshopDetailsKeyboard(String workshopId) {
        return new String[] { CMD_BOOK_WORKSHOP + workshopId, "Book a Seat", CMD_BACK, "Back", CMD_MAIN_MENU, "Main Menu" };
    }

    private String[] supportTopicsKeyboard() {
        return new String[] {
                CMD_SUPPORT_TOPIC + "Booking Problem", "Booking Problem",
                CMD_SUPPORT_TOPIC + "Payment Problem", "Payment Problem",
                CMD_SUPPORT_TOPIC + "Workshop Information", "Workshop Information",
                CMD_SUPPORT_TOPIC + "Membership Problem", "Membership Problem",
                CMD_SUPPORT_TOPIC + "Other", "Other",
                CMD_BACK, "Back",
                CMD_MAIN_MENU, "Main Menu"
        };
    }

    private String[] toArray(List<String> items) {
        String[] arr = new String[items.size()];
        for (int i = 0; i < items.size(); i++) {
            arr[i] = (String) items.get(i);
        }
        return arr;
    }

    private String formatWorkshopDetails(Workshop w) {
        String text = w.name + "\n\n";
        text = text + w.description + "\n\n";
        text = text + "Date: " + w.date + "\n";
        text = text + "Time: " + w.time + "\n";
        text = text + "Duration: " + w.duration + "\n";
        text = text + "Instructor: " + w.instructor + "\n";
        text = text + "Location: " + w.location + "\n";
        text = text + "Price: " + w.price.toPlainString() + " USD\n";
        text = text + "Available seats: " + w.availableSeats;
        return text;
    }

    private String normalizePhone(String input) {
        if (input == null) {
            return null;
        }
        String t = input.trim();
        if (t.length() < 7) {
            return null;
        }
        int digits = 0;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c >= '0' && c <= '9') {
                digits++;
            }
        }
        return digits < 7 ? null : t;
    }

    private boolean isValidEmail(String input) {
        if (input == null) {
            return false;
        }
        String t = input.trim();
        int at = t.indexOf('@');
        int dot = t.lastIndexOf('.');
        if (at <= 0) {
            return false;
        }
        if (dot <= at + 1) {
            return false;
        }
        if (dot >= t.length() - 1) {
            return false;
        }
        return true;
    }

    private UserSession getOrCreateSession(String userId) {
        UserSession s = (UserSession) sessions.get(userId);
        if (s == null) {
            s = new UserSession();
            s.userId = userId;
            s.stage = STAGE_NONE;
            sessions.put(userId, s);
        }
        return s;
    }

    private static class Workshop {
        String id;
        String category;
        String name;
        String description;
        String date;
        String time;
        String duration;
        String instructor;
        String location;
        BigDecimal price;
        int availableSeats;

        Workshop(String id, String category, String name, String description, String date, String time, String duration, String instructor, String location, BigDecimal price, int availableSeats) {
            this.id = id;
            this.category = category;
            this.name = name;
            this.description = description;
            this.date = date;
            this.time = time;
            this.duration = duration;
            this.instructor = instructor;
            this.location = location;
            this.price = price;
            this.availableSeats = availableSeats;
        }
    }

    private static class Plan {
        String id;
        String name;
        String details;
        String currency;
        BigDecimal price;
        int months;

        Plan(String id, String name, String details, String currency, BigDecimal price, int months) {
            this.id = id;
            this.name = name;
            this.details = details;
            this.currency = currency;
            this.price = price;
            this.months = months;
        }
    }

    private static class UserSession {
        String userId;
        String stage;
        String selectedCategory;
        String selectedWorkshopId;
        String supportTopic;
        String fullName;
        String mobile;
        String email;

        void reset() {
            stage = STAGE_NONE;
            selectedCategory = null;
            selectedWorkshopId = null;
            supportTopic = null;
            fullName = null;
            mobile = null;
            email = null;
        }
    }
}
