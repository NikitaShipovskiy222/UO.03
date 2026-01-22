import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

public class Game extends JFrame {
    
    private static Game instance;
    private static long lastFrameTime;
    
    private static int money = 0;
    private static int reputation = 0;
    private static Mode mode = Mode.BOOKING;
    
    private static final int TABLE_COUNT = 10;
    private static final Table[] tables = new Table[TABLE_COUNT];
    private static float bookingRequestX = 200;
    private static float bookingRequestY = -120;
    private static float bookingRequestV = 190;
    private static BookingRequest bookingRequest;
    
    private static final List<MenuItem> menu = new ArrayList<>();
    
    private static final Ingredient[] ingredients = new Ingredient[] {
        new Ingredient("Мясо", 8, 25, 4),
        new Ingredient("Овощи", 10, 18, 5),
        new Ingredient("Сыр", 6, 30, 3),
        new Ingredient("Тесто", 7, 15, 4),
        new Ingredient("Соус", 9, 12, 6),
    };
    private static float supplyX = 560;
    private static float supplyY = -120;
    private static float supplyV = 220;
    private static SupplyCrate supply;
    
    private static int canvasWidth = 900;
    private static int canvasHeight = 600;
    private static GameField gameField;
    
    public static void main(String[] args) {
        initGameData();
        
        instance = new Game();
        instance.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        instance.setLocation(200, 50);
        instance.setSize(900, 600);
        instance.setResizable(false);
        
        gameField = new GameField();
        instance.add(gameField);
        
        gameField.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handleMouseClick(e.getX(), e.getY());
            }
        });
        
        instance.setVisible(true);
        lastFrameTime = System.nanoTime();
        
        while (true) {
            gameField.repaint();
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }
    
    public static void onRepaint(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        if (gameField != null) {
            canvasWidth = gameField.getWidth();
            canvasHeight = gameField.getHeight();
        }
        
        long currentTime = System.nanoTime();
        float deltaTime = (currentTime - lastFrameTime) * 0.000000001f;
        lastFrameTime = currentTime;
        
        tick(deltaTime);
        paintScene(g2);
        updateTitle();
    }
    
    private static void initGameData() {
        int startX = 60;
        int startY = 120;
        int w = 140;
        int h = 90;
        int gapX = 20;
        int gapY = 25;
        for (int i = 0; i < TABLE_COUNT; i++) {
            int row = i / 5;
            int col = i % 5;
            int x = startX + col * (w + gapX);
            int y = startY + row * (h + gapY);
            tables[i] = new Table(i + 1, x, y, w, h);
        }
        
        menu.add(new MenuItem("Пицца", 180, 5));
        menu.add(new MenuItem("Бургер", 160, 6));
        menu.add(new MenuItem("Паста", 150, 4));
        menu.add(new MenuItem("Салат", 110, 7));
        menu.add(new MenuItem("Лимонад", 90, 10));
        
        bookingRequest = BookingRequest.random();
        supply = SupplyCrate.random();
    }
    
    private static void tick(float deltaTime) {
        if (Math.random() < 0.01) {
            Ingredient ing = ingredients[(int) (Math.random() * ingredients.length)];
            ing.consume(1);
        }
        
        long currentTime = System.currentTimeMillis();
        for (Table t : tables) {
            if (t.reserved && t.reservedUntil > 0 && currentTime >= t.reservedUntil) {
                t.clearReservation();
            }
        }
        
        if (mode == Mode.BOOKING) {
            bookingRequestY += bookingRequestV * deltaTime;
            if (bookingRequestY > canvasHeight) {
                reputation = Math.max(0, reputation - 1);
                resetBookingRequest();
            }
        } else if (mode == Mode.WAREHOUSE) {
            supplyY += supplyV * deltaTime;
            if (supplyY > canvasHeight) {
                resetSupply();
            }
        }
    }
    
    private static void handleMouseClick(int x, int y) {
        if (hit(x, y, 20, 15, 200, 40)) {
            mode = Mode.BOOKING;
        } else if (hit(x, y, 240, 15, 200, 40)) {
            mode = Mode.MENU;
        } else if (hit(x, y, 460, 15, 200, 40)) {
            mode = Mode.WAREHOUSE;
        }
        
        switch (mode) {
            case BOOKING:
                handleBookingClick(x, y);
                break;
            case MENU:
                handleMenuClick(x, y);
                break;
            case WAREHOUSE:
                handleWarehouseClick(x, y);
                break;
        }
    }
    
    private static void handleBookingClick(int x, int y) {
        if (bookingRequest != null && hit(x, y, (int) bookingRequestX, (int) bookingRequestY, 220, 90)) {
            Table freeTable = null;
            for (Table t : tables) {
                if (!t.reserved) {
                    freeTable = t;
                    break;
                }
            }
            
            if (freeTable != null) {
                int reservationTime = 10000 + (int) (Math.random() * 5000);
                freeTable.reserved = true;
                freeTable.partySize = bookingRequest.partySize;
                freeTable.reservedUntil = System.currentTimeMillis() + reservationTime;
                
                money += bookingRequest.estimatedBill;
                reputation += 1;
            } else {
                reputation = Math.max(0, reputation - 1);
            }
            
            resetBookingRequest();
        }
    }
    
    private static void handleMenuClick(int x, int y) {
        int startX = 60;
        int startY = 120;
        int rowH = 70;
        for (int i = 0; i < menu.size(); i++) {
            int iy = startY + i * rowH;
            if (hit(x, y, startX, iy, 780, 55)) {
                MenuItem item = menu.get(i);
                if (canCook(item)) {
                    consumeFor(item);
                    money += item.price;
                    reputation += 1;
                    item.sold++;
                } else {
                    reputation = Math.max(0, reputation - 1);
                }
                return;
            }
        }
        
        if (hit(x, y, 60, 500, 180, 50)) {
            menu.add(new MenuItem("Блюдо #" + (menu.size() + 1), 
                120 + (int) (Math.random() * 120), 4 + (int) (Math.random() * 4)));
        } else if (hit(x, y, 260, 500, 180, 50) && !menu.isEmpty()) {
            menu.remove(menu.size() - 1);
        }
    }
    
    private static void handleWarehouseClick(int x, int y) {
        if (supply != null && hit(x, y, (int) supplyX, (int) supplyY, 240, 90)) {
            Ingredient ing = ingredients[supply.ingredientIndex];
            int oldQty = ing.qty;
            ing.qty = Math.min(ing.max, ing.qty + supply.amount);
            money = Math.max(0, money - supply.cost);
            
            if (ing.qty > oldQty) {
                reputation += 1;
            }
            
            resetSupply();
        }
    }
    
    private static boolean canCook(MenuItem item) {
        int need = item.complexity;
        int availableTypes = 0;
        for (Ingredient ing : ingredients) {
            if (ing.qty > 0) availableTypes++;
        }
        return availableTypes >= Math.min(need, ingredients.length);
    }
    
    private static void consumeFor(MenuItem item) {
        int need = item.complexity;
        for (Ingredient ing : ingredients) {
            if (need > 0 && ing.qty > 0) {
                ing.qty--;
                need--;
            }
        }
    }
    
    private static void resetBookingRequest() {
        bookingRequest = BookingRequest.random();
        bookingRequestY = -120;
        bookingRequestX = 60 + (float) (Math.random() * (Math.max(400, canvasWidth) - 320));
        bookingRequestV = 190 + (float) (Math.random() * 120);
    }
    
    private static void resetSupply() {
        supply = SupplyCrate.random();
        supplyY = -120;
        supplyX = 60 + (float) (Math.random() * (Math.max(420, canvasWidth) - 340));
        supplyV = 210 + (float) (Math.random() * 140);
    }
    
    private static void updateTitle() {
        if (instance != null) {
            instance.setTitle("Resto Manager — Деньги: " + money + 
                " | Репутация: " + reputation + " | Режим: " + mode.title);
        }
    }
    
    private static boolean hit(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
    
    private static void paintScene(Graphics2D g) {
        g.setColor(new Color(245, 244, 240));
        g.fillRect(0, 0, canvasWidth, canvasHeight);
        
        paintTopBar(g);
        
        switch (mode) {
            case BOOKING:
                paintBooking(g);
                break;
            case MENU:
                paintMenu(g);
                break;
            case WAREHOUSE:
                paintWarehouse(g);
                break;
        }
    }
    
    private static void paintTopBar(Graphics2D g) {
        g.setColor(new Color(30, 30, 30));
        g.fillRoundRect(10, 10, canvasWidth - 20, 55, 16, 16);
        
        paintModeButton(g, "Бронь", 20, 15, mode == Mode.BOOKING);
        paintModeButton(g, "Меню", 240, 15, mode == Mode.MENU);
        paintModeButton(g, "Склад", 460, 15, mode == Mode.WAREHOUSE);
        
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.setColor(new Color(235, 235, 235));
        g.drawString("Клики по объектам", canvasWidth - 155, 42);
    }
    
    private static void paintModeButton(Graphics2D g, String text, int x, int y, boolean active) {
        g.setColor(active ? new Color(255, 197, 66) : new Color(75, 75, 75));
        g.fillRoundRect(x, y, 200, 40, 14, 14);
        g.setColor(new Color(25, 25, 25));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, 200, 40, 14, 14);
        
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.setColor(new Color(20, 20, 20));
        g.drawString(text, x + 75, y + 26);
    }
    
    private static void paintBooking(Graphics2D g) {
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.setColor(new Color(35, 35, 35));
        g.drawString("Ресторан: бронирование столов — кликни на падающий запрос!", 60, 105);
        
        for (Table t : tables) {
            g.setColor(t.reserved ? new Color(255, 111, 97) : new Color(107, 203, 119));
            g.fillRoundRect(t.x, t.y, t.w, t.h, 18, 18);
            g.setColor(new Color(30, 30, 30));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(t.x, t.y, t.w, t.h, 18, 18);
            
            g.setFont(new Font("SansSerif", Font.BOLD, 16));
            g.drawString("Стол #" + t.id, t.x + 14, t.y + 28);
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            if (t.reserved) {
                long remaining = Math.max(0, t.reservedUntil - System.currentTimeMillis());
                int seconds = (int) Math.ceil(remaining / 1000.0);
                g.drawString("Занят: " + t.partySize + " чел.", t.x + 14, t.y + 50);
                g.drawString("Еще: " + seconds + " сек", t.x + 14, t.y + 70);
            } else {
                g.drawString("Свободен", t.x + 14, t.y + 54);
                g.drawString("Ждет бронь", t.x + 14, t.y + 72);
            }
        }
        
        if (bookingRequest != null) {
            g.setColor(new Color(70, 132, 255));
            g.fillRoundRect((int) bookingRequestX, (int) bookingRequestY, 220, 90, 18, 18);
            g.setColor(new Color(20, 20, 20));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect((int) bookingRequestX, (int) bookingRequestY, 220, 90, 18, 18);
            
            g.setFont(new Font("SansSerif", Font.BOLD, 16));
            g.drawString("Запрос на бронь", (int) bookingRequestX + 18, (int) bookingRequestY + 30);
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.drawString("Гостей: " + bookingRequest.partySize, (int) bookingRequestX + 18, (int) bookingRequestY + 52);
            g.drawString("Чек: ~" + bookingRequest.estimatedBill, (int) bookingRequestX + 18, (int) bookingRequestY + 72);
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.setColor(new Color(255, 255, 255));
            g.drawString("КЛИКНИ МЕНЯ!", (int) bookingRequestX + 18, (int) bookingRequestY + 15);
        }
    }
    
    private static void paintMenu(Graphics2D g) {
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.setColor(new Color(35, 35, 35));
        g.drawString("Меню: клик по блюду = продать 1 порцию", 60, 105);
        
        int startX = 60;
        int startY = 120;
        int rowH = 70;
        for (int i = 0; i < menu.size(); i++) {
            int y = startY + i * rowH;
            MenuItem item = menu.get(i);
            g.setColor(new Color(255, 255, 255));
            g.fillRoundRect(startX, y, 780, 55, 16, 16);
            g.setColor(new Color(30, 30, 30));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(startX, y, 780, 55, 16, 16);
            
            g.setFont(new Font("SansSerif", Font.BOLD, 16));
            g.drawString(item.name, startX + 18, y + 25);
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.drawString("Цена: " + item.price + " | Сложность: " + item.complexity + " | Продано: " + item.sold, 
                startX + 18, y + 45);
            
            boolean ok = canCook(item);
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.setColor(ok ? new Color(20, 140, 60) : new Color(180, 45, 45));
            g.drawString(ok ? "Можно готовить" : "Не хватает ингредиентов", startX + 600, y + 35);
        }
        
        g.setColor(new Color(255, 197, 66));
        g.fillRoundRect(60, 500, 180, 50, 16, 16);
        g.setColor(new Color(30, 30, 30));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(60, 500, 180, 50, 16, 16);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.drawString("+ Добавить блюдо", 78, 532);
        
        g.setColor(new Color(245, 120, 120));
        g.fillRoundRect(260, 500, 180, 50, 16, 16);
        g.setColor(new Color(30, 30, 30));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(260, 500, 180, 50, 16, 16);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.drawString("- Удалить блюдо", 282, 532);
        
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(new Color(60, 60, 60));
        g.drawString("Совет: если не хватает ингредиентов — перейди в «Склад» и докупи.", 480, 532);
    }
    
    private static void paintWarehouse(Graphics2D g) {
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.setColor(new Color(35, 35, 35));
        g.drawString("Склад: кликни на падающую поставку, чтобы пополнить ингредиенты!", 60, 105);
        
        int startX = 60;
        int startY = 140;
        int rowH = 70;
        for (int i = 0; i < ingredients.length; i++) {
            int y = startY + i * rowH;
            Ingredient ing = ingredients[i];
            
            g.setColor(new Color(255, 255, 255));
            g.fillRoundRect(startX, y, 780, 55, 16, 16);
            g.setColor(new Color(30, 30, 30));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(startX, y, 780, 55, 16, 16);
            
            g.setFont(new Font("SansSerif", Font.BOLD, 16));
            g.setColor(new Color(35, 35, 35));
            g.drawString(ing.name, startX + 18, y + 25);
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.drawString("Кол-во: " + ing.qty + "/" + ing.max + " | Цена за 1: " + ing.unitCost, 
                startX + 18, y + 45);
            
            int barX = startX + 500;
            int barY = y + 16;
            int barW = 260;
            int barH = 22;
            g.setColor(new Color(230, 230, 230));
            g.fillRoundRect(barX, barY, barW, barH, 12, 12);
            float pct = ing.max == 0 ? 0 : (float) ing.qty / (float) ing.max;
            g.setColor(pct > 0.33f ? new Color(107, 203, 119) : new Color(255, 111, 97));
            g.fillRoundRect(barX, barY, (int) (barW * pct), barH, 12, 12);
            g.setColor(new Color(30, 30, 30));
            g.drawRoundRect(barX, barY, barW, barH, 12, 12);
        }
        
        if (supply != null) {
            Ingredient ing = ingredients[supply.ingredientIndex];
            g.setColor(new Color(160, 120, 255));
            g.fillRoundRect((int) supplyX, (int) supplyY, 240, 90, 18, 18);
            g.setColor(new Color(20, 20, 20));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect((int) supplyX, (int) supplyY, 240, 90, 18, 18);
            
            g.setFont(new Font("SansSerif", Font.BOLD, 16));
            g.drawString("Поставка", (int) supplyX + 18, (int) supplyY + 30);
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.drawString(ing.name + " +" + supply.amount, (int) supplyX + 18, (int) supplyY + 52);
            g.drawString("Стоимость: " + supply.cost, (int) supplyX + 18, (int) supplyY + 72);
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.setColor(new Color(255, 255, 255));
            g.drawString("КЛИКНИ МЕНЯ!", (int) supplyX + 18, (int) supplyY + 15);
        }
    }
    
    public static class GameField extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            onRepaint(g);
        }
    }
    
    private enum Mode {
        BOOKING("Бронь"),
        MENU("Меню"),
        WAREHOUSE("Склад");
        
        final String title;
        Mode(String title) { this.title = title; }
    }
    
    private static class Table {
        final int id;
        final int x;
        final int y;
        final int w;
        final int h;
        boolean reserved = false;
        int partySize = 0;
        long reservedUntil = 0;
        
        Table(int id, int x, int y, int w, int h) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
        
        void clearReservation() {
            reserved = false;
            partySize = 0;
            reservedUntil = 0;
        }
    }
    
    private static class BookingRequest {
        final int partySize;
        final int estimatedBill;
        
        BookingRequest(int partySize, int estimatedBill) {
            this.partySize = partySize;
            this.estimatedBill = estimatedBill;
        }
        
        static BookingRequest random() {
            int party = 1 + (int) (Math.random() * 6);
            int bill = 80 * party + (int) (Math.random() * 120);
            return new BookingRequest(party, bill);
        }
    }
    
    private static class MenuItem {
        final String name;
        final int price;
        final int complexity;
        int sold = 0;
        
        MenuItem(String name, int price, int complexity) {
            this.name = name;
            this.price = price;
            this.complexity = Math.max(1, complexity);
        }
    }
    
    private static class Ingredient {
        final String name;
        final int max;
        final int unitCost;
        int qty;
        
        Ingredient(String name, int qty, int unitCost, int max) {
            this.name = name;
            this.qty = qty;
            this.unitCost = unitCost;
            this.max = Math.max(1, max);
        }
        
        void consume(int amount) {
            this.qty = Math.max(0, this.qty - amount);
        }
    }
    
    private static class SupplyCrate {
        final int ingredientIndex;
        final int amount;
        final int cost;
        
        SupplyCrate(int ingredientIndex, int amount, int cost) {
            this.ingredientIndex = ingredientIndex;
            this.amount = amount;
            this.cost = cost;
        }
        
        static SupplyCrate random() {
            int idx = (int) (Math.random() * ingredients.length);
            int amt = 1 + (int) (Math.random() * 3);
            int c = ingredients[idx].unitCost * amt;
            c += (int) (Math.random() * 10) - 5;
            c = Math.max(1, c);
            return new SupplyCrate(idx, amt, c);
        }
    }
}
