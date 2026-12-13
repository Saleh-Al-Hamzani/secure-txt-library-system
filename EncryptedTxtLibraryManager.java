package libery_System;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.GradientPaint;
import java.awt.BasicStroke;
import java.awt.Polygon;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.net.URISyntaxException;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import javax.crypto.KeyGenerator;
import java.util.EnumSet;
import java.util.Set;
import java.nio.file.attribute.PosixFilePermission;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Library storage system.
 *
 * Features:
 * - Add, search, view, edit, remove and sell books.
 * - Preserves the original five-file storage layout: EN.txt, ETYP.txt,
 *   EPG.txt, NPR.txt and NF.txt.
 * - Each text file is encrypted at rest with AES-256-GCM.
 * - Existing plaintext files are read and encrypted in place on first launch.
 *
 * The encryption key is stored separately in the current user's home directory.
 */
public class EncryptedTxtLibraryManager extends JFrame {

    private static final long serialVersionUID = 1L;

    // Warm, paper-inspired palette based on the supplied Library Management design.
    private static final Color BACKGROUND = new Color(246, 242, 236);
    private static final Color NAVY = new Color(52, 39, 32);
    private static final Color BLUE = new Color(151, 75, 31);
    private static final Color TEAL = new Color(20, 132, 91);
    private static final Color TEXT = new Color(28, 22, 19);
    private static final Color MUTED = new Color(116, 102, 92);
    private static final Color WHITE = new Color(255, 252, 247);
    private static final Color DANGER = new Color(181, 58, 52);
    private static final Color TAUPE = new Color(211, 196, 184);

    private static final String[] BOOK_TYPES = {
            "Fiction", "Non-Fiction", "Science", "Technology", "History",
            "Biography", "Education", "Fantasy", "Mystery", "Children",
            "Reference", "Poetry", "Religion", "Other", "Unspecified"
    };

    private final LibraryRepository repository;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);

    private final BookTableModel tableModel = new BookTableModel();
    private JTable bookTable;
    private TableRowSorter<BookTableModel> tableSorter;
    private JTextField searchField;
    private JLabel inventoryCountLabel;
    private JLabel homeBookCountLabel;
    private JLabel homePagesLabel;
    private JLabel homeValueLabel;
    private JLabel inventoryStatusLabel;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Swing's default look and feel is a safe fallback.
            }

            try {
                EncryptedTxtLibraryManager app =
                        new EncryptedTxtLibraryManager();
                app.setVisible(true);

                if (app.repository.getImportedCount() > 0) {
                    JOptionPane.showMessageDialog(
                            app,
                            app.repository.getImportedCount()
                                    + " book(s) were imported from your old text files.\n"
                                    + "Your original five text files (EN.txt, ETYP.txt, EPG.txt, "
                                    + "NPR.txt and NF.txt) are still used and are now encrypted."
                                    + "\nKeep the encryption key in your user profile safe.",
                            "Data migration completed",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                }
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "Library text files could not be opened or secured.\n\n"
                                + ex.getMessage()
                                + "\n\nDo not delete or replace the library_storage.key file in your user profile.",
                        "Storage error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }

    public EncryptedTxtLibraryManager() throws IOException {
        super("Library Management System");
        this.repository = LibraryRepository.load();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 620));
        setSize(1100, 720);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);

        cards.setBackground(BACKGROUND);
        cards.add(buildHomePanel(), "HOME");
        cards.add(buildInventoryPanel(), "INVENTORY");
        add(cards, BorderLayout.CENTER);

        refreshAll();
        cardLayout.show(cards, "HOME");
    }

    private JPanel buildHeader() {
        return new HeroHeader();
    }

    /** Custom-painted hero banner that follows the supplied reference image. */
    private static final class HeroHeader extends JPanel {
        private static final long serialVersionUID = 1L;

        HeroHeader() {
            setOpaque(true);
            setBackground(BACKGROUND);
            setPreferredSize(new Dimension(1100, 250));
            setMinimumSize(new Dimension(760, 220));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            g.setColor(new Color(248, 245, 240));
            g.fillRect(0, 0, w, h);

            Polygon rightPanel = new Polygon(
                    new int[] { (int) (w * 0.56), w, w, (int) (w * 0.48) },
                    new int[] { 0, 0, h, h }, 4);
            g.setPaint(new GradientPaint((int) (w * 0.50), 0, new Color(225, 215, 207),
                    w, h, TAUPE));
            g.fillPolygon(rightPanel);

            g.setColor(new Color(232, 224, 217, 150));
            Polygon fold = new Polygon(
                    new int[] { (int) (w * 0.56), (int) (w * 0.60), (int) (w * 0.48) },
                    new int[] { 0, 0, h }, 3);
            g.fillPolygon(fold);

            int left = Math.max(26, (int) (w * 0.065));
            int titleSize = Math.max(28, Math.min(43, h / 5));
            g.setColor(Color.BLACK);
            g.setFont(new Font("SansSerif", Font.BOLD, titleSize));
            int titleY = (int) (h * 0.47);
            g.drawString("Library", left, titleY);
            g.drawString("Management", left, titleY + (int) (titleSize * 1.12));

            int bannerY = titleY + (int) (titleSize * 1.32);
            int bannerW = Math.min((int) (w * 0.37), 390);
            int bannerH = Math.max(38, (int) (h * 0.20));
            g.setColor(new Color(151, 75, 31));
            g.fillRect(left, bannerY, bannerW, bannerH);
            g.setColor(new Color(255, 251, 245));
            g.setFont(new Font("SansSerif", Font.PLAIN, Math.max(22, bannerH - 9)));
            g.drawString("System Design", left + 12, bannerY + bannerH - 10);

            drawBookcase(g, (int) (w * 0.675), (int) (h * 0.15), (int) (w * 0.18), (int) (h * 0.64));
            drawStackedBooks(g, (int) (w * 0.58), (int) (h * 0.79), (int) (w * 0.26));
            drawHourglass(g, (int) (w * 0.82), (int) (h * 0.54), Math.max(52, (int) (w * 0.075)), (int) (h * 0.39));
            drawBrandMark(g, (int) (w * 0.93), Math.max(20, (int) (h * 0.10)), Math.max(24, (int) (w * 0.05)));
            g.dispose();
        }

        private void drawBookcase(Graphics2D g, int x, int y, int width, int height) {
            g.setColor(new Color(128, 55, 28));
            g.fillRoundRect(x, y, width, height, 4, 4);
            g.setColor(new Color(177, 82, 39));
            g.fillRect(x + 5, y + 5, width - 10, height - 10);
            int shelfCount = 4;
            int shelfHeight = (height - 12) / shelfCount;
            Color[] colors = {
                    new Color(191, 91, 52), new Color(210, 120, 61),
                    new Color(144, 74, 50), new Color(184, 91, 52),
                    new Color(201, 131, 83), new Color(155, 91, 67)
            };
            for (int row = 0; row < shelfCount; row++) {
                int baseY = y + 7 + row * shelfHeight;
                int cursor = x + 10;
                int index = 0;
                while (cursor < x + width - 12) {
                    int bookWidth = Math.min(13 + ((index * 7) % 9), x + width - 12 - cursor);
                    int bookHeight = shelfHeight - 13 - ((index % 3) * 2);
                    int bookY = baseY + shelfHeight - bookHeight - 4;
                    g.setColor(colors[(index + row) % colors.length]);
                    g.fillRoundRect(cursor, bookY, bookWidth, bookHeight, 2, 2);
                    g.setColor(new Color(255, 218, 174, 100));
                    g.drawLine(cursor + 3, bookY + 4, cursor + 3, bookY + bookHeight - 4);
                    cursor += bookWidth + 2;
                    index++;
                }
                g.setColor(new Color(111, 48, 27));
                g.fillRect(x + 5, baseY + shelfHeight - 4, width - 10, 5);
            }
            g.setColor(new Color(232, 152, 91));
            g.setStroke(new BasicStroke(2f));
            g.drawRect(x + 2, y + 2, width - 4, height - 4);
        }

        private void drawStackedBooks(Graphics2D g, int x, int y, int width) {
            int bookH = Math.max(18, getHeight() / 9);
            g.setColor(new Color(235, 145, 32));
            g.fillRoundRect(x, y, width * 3 / 5, bookH, 12, 12);
            g.setColor(new Color(251, 190, 65));
            g.fillRect(x, y + 4, 9, bookH - 8);
            g.setColor(new Color(229, 239, 241));
            g.fillRoundRect(x + 12, y + 3, width * 3 / 5 - 22, bookH - 6, 5, 5);
            g.setColor(new Color(103, 159, 176));
            g.drawLine(x + 24, y + 8, x + width * 3 / 5 - 18, y + 8);
            g.drawLine(x + 24, y + bookH - 8, x + width * 3 / 5 - 18, y + bookH - 8);

            int topY = y - bookH + 2;
            g.setColor(new Color(28, 170, 126));
            g.fillRoundRect(x + 18, topY, width * 3 / 5, bookH, 10, 10);
            g.setColor(new Color(222, 241, 238));
            g.fillRoundRect(x + 80, topY + 3, width * 3 / 5 - 66, bookH - 6, 4, 4);
            g.setColor(new Color(109, 178, 164));
            g.drawLine(x + 91, topY + 8, x + width * 3 / 5 + 8, topY + 8);
            g.drawLine(x + 91, topY + bookH - 8, x + width * 3 / 5 + 8, topY + bookH - 8);
        }

        private void drawHourglass(Graphics2D g, int x, int y, int width, int height) {
            int neck = x + width / 2;
            g.setColor(new Color(37, 139, 186));
            g.fillRoundRect(x, y, width, 9, 8, 8);
            g.fillRoundRect(x, y + height - 9, width, 9, 8, 8);
            Polygon glass = new Polygon(
                    new int[] { x + 8, x + width - 8, neck + 7, neck - 7 },
                    new int[] { y + 11, y + 11, y + height - 11, y + height - 11 }, 4);
            g.setColor(new Color(248, 248, 244, 235));
            g.fillPolygon(glass);
            Polygon sandTop = new Polygon(
                    new int[] { x + 13, x + width - 13, neck + 3, neck - 3 },
                    new int[] { y + 19, y + 19, y + height / 2 - 5, y + height / 2 - 5 }, 4);
            g.setColor(new Color(245, 156, 32));
            g.fillPolygon(sandTop);
            Polygon sandBottom = new Polygon(
                    new int[] { neck - 3, neck + 3, x + width - 13, x + 13 },
                    new int[] { y + height / 2 + 5, y + height / 2 + 5, y + height - 18, y + height - 18 }, 4);
            g.fillPolygon(sandBottom);
            g.setColor(new Color(244, 163, 46));
            g.fillOval(neck - 7, y - 13, 14, 14);
            g.setColor(new Color(244, 149, 35));
            g.setStroke(new BasicStroke(2f));
            g.drawArc(x + 7, y - 35, width - 8, 48, 260, 95);
            g.drawArc(x + 15, y - 47, width - 8, 62, 260, 95);
        }

        private void drawBrandMark(Graphics2D g, int centerX, int centerY, int size) {
            g.setColor(new Color(17, 139, 91));
            g.setStroke(new BasicStroke(Math.max(2.5f, size / 12f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int r = size / 3;
            g.drawArc(centerX - r - 8, centerY - r, r * 2, r * 2, 205, 310);
            g.drawArc(centerX + 2, centerY - r, r * 2, r * 2, 25, 310);
            g.drawLine(centerX - r - 3, centerY, centerX + r + 7, centerY);
        }
    }

    private JPanel buildHomePanel() {
        JPanel home = new JPanel(new BorderLayout(24, 24));
        home.setBackground(BACKGROUND);
        home.setBorder(BorderFactory.createEmptyBorder(30, 34, 34, 34));

        JPanel welcome = new JPanel(new BorderLayout(0, 8));
        welcome.setOpaque(false);

        JLabel heading = new JLabel("Welcome back");
        heading.setFont(new Font("SansSerif", Font.BOLD, 27));
        heading.setForeground(TEXT);

        JLabel description = new JLabel(
                "Choose an action below to manage your library."
        );
        description.setFont(new Font("SansSerif", Font.PLAIN, 14));
        description.setForeground(MUTED);

        welcome.add(heading, BorderLayout.NORTH);
        welcome.add(description, BorderLayout.SOUTH);
        home.add(welcome, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 24));
        center.setOpaque(false);

        JPanel statistics = new JPanel(new java.awt.GridLayout(1, 3, 16, 0));
        statistics.setOpaque(false);

        homeBookCountLabel = new JLabel("0");
        homePagesLabel = new JLabel("0");
        homeValueLabel = new JLabel("0");

        statistics.add(createStatCard("BOOKS IN LIBRARY", homeBookCountLabel, BLUE));
        statistics.add(createStatCard("TOTAL PAGES", homePagesLabel, TEAL));
        statistics.add(createStatCard("INVENTORY VALUE", homeValueLabel, new Color(130, 92, 180)));

        center.add(statistics, BorderLayout.NORTH);

        JPanel actions = new JPanel(new java.awt.GridLayout(1, 2, 16, 0));
        actions.setOpaque(false);

        JButton addButton = createActionButton("Add a New Book", BLUE);
        addButton.addActionListener(e -> addBook());

        JButton inventoryButton = createActionButton("Open Library Inventory", TEAL);
        inventoryButton.addActionListener(e -> showInventory());

        actions.add(createActionCard(
                "ADD A BOOK",
                "Enter a new title, category, page count, price and format.",
                addButton
        ));
        actions.add(createActionCard(
                "MANAGE BOOKS",
                "Search the collection, inspect book details, edit records, remove or sell books.",
                inventoryButton
        ));

        center.add(actions, BorderLayout.CENTER);
        home.add(center, BorderLayout.CENTER);

        JLabel storageNote = new JLabel(
                "Encrypted TXT files are stored in your Windows user profile (LocalAppData)."
        );
        storageNote.setForeground(MUTED);
        storageNote.setFont(new Font("SansSerif", Font.PLAIN, 11));
        home.add(storageNote, BorderLayout.SOUTH);

        return home;
    }

    private JPanel createStatCard(String caption, JLabel value, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(228, 233, 240)),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));

        JLabel label = new JLabel(caption);
        label.setForeground(MUTED);
        label.setFont(new Font("SansSerif", Font.BOLD, 11));

        value.setForeground(accent);
        value.setFont(new Font("SansSerif", Font.BOLD, 29));

        card.add(label, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel createActionCard(String heading, String description, JButton button) {
        JPanel card = new JPanel(new BorderLayout(0, 14));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(228, 233, 240)),
                BorderFactory.createEmptyBorder(22, 22, 22, 22)
        ));

        JLabel title = new JLabel(heading);
        title.setForeground(TEXT);
        title.setFont(new Font("SansSerif", Font.BOLD, 15));

        JLabel details = new JLabel(
                "<html><div style='width:260px'>" + description + "</div></html>"
        );
        details.setForeground(MUTED);
        details.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(title, BorderLayout.NORTH);
        content.add(details, BorderLayout.CENTER);

        card.add(content, BorderLayout.CENTER);
        card.add(button, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildInventoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(16, 16));
        panel.setBackground(BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(22, 28, 24, 28));

        JPanel top = new JPanel(new BorderLayout(12, 12));
        top.setOpaque(false);

        JPanel titleArea = new JPanel(new BorderLayout(0, 5));
        titleArea.setOpaque(false);

        JLabel title = new JLabel("Library inventory");
        title.setForeground(TEXT);
        title.setFont(new Font("SansSerif", Font.BOLD, 24));

        JLabel description = new JLabel("Select a book to view, edit, remove or sell it.");
        description.setForeground(MUTED);
        description.setFont(new Font("SansSerif", Font.PLAIN, 12));

        titleArea.add(title, BorderLayout.NORTH);
        titleArea.add(description, BorderLayout.SOUTH);

        JButton backButton = createButton("Back to Home", NAVY);
        backButton.addActionListener(e -> showHome());

        top.add(titleArea, BorderLayout.WEST);
        top.add(backButton, BorderLayout.EAST);

        JPanel tools = new JPanel(new BorderLayout(12, 0));
        tools.setOpaque(false);

        searchField = new JTextField();
        searchField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        searchField.setToolTipText("Search by title, category or format");
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 222, 232)),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));

        tools.add(searchField, BorderLayout.CENTER);

        JButton addButton = createButton("+ Add Book", BLUE);
        addButton.addActionListener(e -> addBook());
        tools.add(addButton, BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 17));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(tools, BorderLayout.SOUTH);
        panel.add(north, BorderLayout.NORTH);

        bookTable = new JTable(tableModel);
        bookTable.setRowHeight(34);
        bookTable.setFont(new Font("SansSerif", Font.PLAIN, 13));
        bookTable.setForeground(TEXT);
        bookTable.setBackground(WHITE);
        bookTable.setSelectionBackground(new Color(218, 232, 250));
        bookTable.setSelectionForeground(TEXT);
        bookTable.setGridColor(new Color(235, 239, 244));
        bookTable.setShowVerticalLines(false);
        bookTable.setFillsViewportHeight(true);
        bookTable.setAutoCreateRowSorter(false);
        bookTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        bookTable.getTableHeader().setForeground(TEXT);
        bookTable.getTableHeader().setBackground(new Color(235, 240, 247));
        bookTable.getTableHeader().setPreferredSize(new Dimension(0, 38));

        tableSorter = new TableRowSorter<>(tableModel);
        bookTable.setRowSorter(tableSorter);

        bookTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && bookTable.getSelectedRow() >= 0) {
                    showSelectedBookDetails();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(bookTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(225, 231, 239)));
        scrollPane.getViewport().setBackground(WHITE);
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(12, 0));
        bottom.setOpaque(false);

        inventoryCountLabel = new JLabel("0 books");
        inventoryCountLabel.setForeground(MUTED);
        inventoryCountLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        inventoryStatusLabel = new JLabel("Double-click a row to view full information.");
        inventoryStatusLabel.setForeground(MUTED);
        inventoryStatusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));

        JPanel labels = new JPanel(new BorderLayout(0, 4));
        labels.setOpaque(false);
        labels.add(inventoryCountLabel, BorderLayout.NORTH);
        labels.add(inventoryStatusLabel, BorderLayout.SOUTH);

        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        JButton detailsButton = createButton("Details", NAVY);
        detailsButton.addActionListener(e -> showSelectedBookDetails());

        JButton editButton = createButton("Edit", BLUE);
        editButton.addActionListener(e -> editSelectedBook());

        JButton removeButton = createButton("Remove", DANGER);
        removeButton.addActionListener(e -> removeSelectedBook(false));

        JButton sellButton = createButton("Sell", TEAL);
        sellButton.addActionListener(e -> removeSelectedBook(true));

        actions.add(detailsButton);
        actions.add(editButton);
        actions.add(removeButton);
        actions.add(sellButton);

        bottom.add(labels, BorderLayout.WEST);
        bottom.add(actions, BorderLayout.EAST);
        panel.add(bottom, BorderLayout.SOUTH);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applySearchFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applySearchFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applySearchFilter();
            }
        });

        return panel;
    }

    private JButton createActionButton(String text, Color background) {
        JButton button = createButton(text, background);
        button.setPreferredSize(new Dimension(220, 44));
        return button;
    }

    private JButton createButton(String text, Color background) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setForeground(WHITE);
        button.setBackground(background);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private void addBook() {
        Book newBook = showBookForm(null);
        if (newBook == null) {
            return;
        }

        if (hasDuplicateTitle(newBook.getTitle(), null)) {
            showError("A book with this title already exists.");
            return;
        }

        repository.getBooks().add(newBook);
        try {
            repository.save();
            refreshAll();
            showInventory();
            JOptionPane.showMessageDialog(
                    this, "The book was added successfully.",
                    "Book added", JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IOException ex) {
            repository.getBooks().remove(newBook);
            showError("The book could not be saved.\n" + ex.getMessage());
        }
    }

    private void editSelectedBook() {
        Book selected = getSelectedBook();
        if (selected == null) {
            showError("Please select a book first.");
            return;
        }

        Book updated = showBookForm(selected);
        if (updated == null) {
            return;
        }

        if (hasDuplicateTitle(updated.getTitle(), selected)) {
            showError("Another book already uses this title.");
            return;
        }

        int index = repository.getBooks().indexOf(selected);
        if (index < 0) {
            showError("This book is no longer in the inventory. Refresh and try again.");
            return;
        }

        repository.getBooks().set(index, updated);
        try {
            repository.save();
            refreshAll();
            selectBook(updated);
            inventoryStatusLabel.setText("Book information updated successfully.");
        } catch (IOException ex) {
            repository.getBooks().set(index, selected);
            refreshAll();
            showError("The changes could not be saved.\n" + ex.getMessage());
        }
    }

    private Book showBookForm(Book existing) {
        JTextField titleField = new JTextField(existing == null ? "" : existing.getTitle(), 24);
        JComboBox<String> categoryField = new JComboBox<>(BOOK_TYPES);
        categoryField.setMaximumRowCount(12);
        categoryField.setFont(new Font("SansSerif", Font.PLAIN, 13));
        if (existing != null) {
            String oldCategory = existing.getCategory();
            boolean found = false;
            for (int i = 0; i < categoryField.getItemCount(); i++) {
                if (categoryField.getItemAt(i).equalsIgnoreCase(oldCategory)) {
                    categoryField.setSelectedIndex(i);
                    found = true;
                    break;
                }
            }
            // Preserve categories already present in older library records.
            if (!found) {
                categoryField.addItem(oldCategory);
                categoryField.setSelectedItem(oldCategory);
            }
        } else {
            categoryField.setSelectedItem("Fiction");
        }

        JTextField pagesField = new JTextField(
                existing == null ? "" : String.valueOf(existing.getPages()), 24
        );
        ((AbstractDocument) pagesField.getDocument()).setDocumentFilter(new NumericDocumentFilter(false));

        JTextField priceField = new JTextField(
                existing == null ? "" : existing.getPrice().toPlainString(), 24
        );
        ((AbstractDocument) priceField.getDocument()).setDocumentFilter(new NumericDocumentFilter(true));

        JTextField formatField = new JTextField(existing == null ? "" : existing.getFormat(), 24);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        addFormRow(form, 0, "Book title", titleField);
        addFormRow(form, 1, "Category / Type", categoryField);
        addFormRow(form, 2, "Number of pages", pagesField);
        addFormRow(form, 3, "Price", priceField);
        addFormRow(form, 4, "Format", formatField);

        String dialogTitle = existing == null ? "Add a New Book" : "Edit Book Information";

        while (true) {
            int result = JOptionPane.showConfirmDialog(
                    this,
                    form,
                    dialogTitle,
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE
            );

            if (result != JOptionPane.OK_OPTION) {
                return null;
            }

            String title = titleField.getText().trim();
            String category = String.valueOf(categoryField.getSelectedItem()).trim();
            String format = formatField.getText().trim();

            if (title.isEmpty() || category.isEmpty() || format.isEmpty()) {
                showError("Title, book type and format are required.");
                continue;
            }

            int pages;
            try {
                pages = Integer.parseInt(pagesField.getText().trim());
                if (pages <= 0) {
                    showError("The number of pages must be greater than zero.");
                    continue;
                }
            } catch (NumberFormatException ex) {
                showError("Pages must contain digits only. Enter a whole number.");
                continue;
            }

            BigDecimal price;
            try {
                price = new BigDecimal(priceField.getText().trim().replace(',', '.'));
                if (price.compareTo(BigDecimal.ZERO) < 0) {
                    showError("The price cannot be negative.");
                    continue;
                }
            } catch (NumberFormatException ex) {
                showError("Price must be numeric, for example 25 or 25.50.");
                continue;
            }

            return new Book(title, category, pages, price, format);
        }
    }

    /** Allows digits only for page counts, or digits plus one decimal separator for prices. */
    private static final class NumericDocumentFilter extends DocumentFilter {
        private final boolean allowDecimal;

        NumericDocumentFilter(boolean allowDecimal) {
            this.allowDecimal = allowDecimal;
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                throws BadLocationException {
            replace(fb, offset, 0, string, attr);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            String insertion = text == null ? "" : text;
            String current = fb.getDocument().getText(0, fb.getDocument().getLength());
            String candidate = current.substring(0, offset) + insertion
                    + current.substring(offset + length);
            if (isAllowed(candidate)) {
                fb.replace(offset, length, insertion, attrs);
            }
            // Invalid characters are ignored immediately rather than being accepted then rejected later.
        }

        private boolean isAllowed(String value) {
            if (value.isEmpty()) {
                return true;
            }
            if (!allowDecimal) {
                return value.matches("\\d+");
            }
            return value.matches("\\d*(?:[.,]\\d*)?");
        }
    }

    private void addFormRow(JPanel panel, int row, String labelText, Component field) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(7, 5, 7, 14);

        JLabel label = new JLabel(labelText + ":");
        label.setFont(new Font("SansSerif", Font.PLAIN, 12));
        panel.add(label, labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(7, 5, 7, 5);
        panel.add(field, fieldConstraints);
    }

    private boolean hasDuplicateTitle(String title, Book bookBeingEdited) {
        for (Book book : repository.getBooks()) {
            if (book != bookBeingEdited
                    && book.getTitle().equalsIgnoreCase(title.trim())) {
                return true;
            }
        }
        return false;
    }

    private void removeSelectedBook(boolean isSale) {
        Book selected = getSelectedBook();
        if (selected == null) {
            showError("Please select a book first.");
            return;
        }

        String action = isSale ? "sell" : "remove";
        String message = isSale
                ? "Confirm the sale of \"" + selected.getTitle() + "\"?\n"
                    + "The book will be removed from the active inventory."
                : "Are you sure you want to remove \"" + selected.getTitle() + "\"?";

        int answer = JOptionPane.showConfirmDialog(
                this,
                message,
                isSale ? "Confirm Sale" : "Confirm Removal",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        int index = repository.getBooks().indexOf(selected);
        if (index < 0) {
            showError("This book is no longer in the inventory.");
            return;
        }

        repository.getBooks().remove(index);
        try {
            repository.save();
            refreshAll();
            inventoryStatusLabel.setText(
                    isSale ? "Book sold and removed from inventory."
                            : "Book removed from inventory."
            );
        } catch (IOException ex) {
            repository.getBooks().add(index, selected);
            refreshAll();
            showError("The operation could not be saved.\n" + ex.getMessage());
        }
    }

    private void showSelectedBookDetails() {
        Book selected = getSelectedBook();
        if (selected == null) {
            showError("Please select a book first.");
            return;
        }

        JPanel details = new JPanel(new GridBagLayout());
        details.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        addDetailRow(details, 0, "Title", selected.getTitle());
        addDetailRow(details, 1, "Category / Type", selected.getCategory());
        addDetailRow(details, 2, "Pages", String.valueOf(selected.getPages()));
        addDetailRow(details, 3, "Price", selected.getPrice().toPlainString());
        addDetailRow(details, 4, "Format", selected.getFormat());

        JOptionPane.showMessageDialog(
                this,
                details,
                "Book Information",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void addDetailRow(JPanel panel, int row, String label, String value) {
        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = row;
        left.anchor = GridBagConstraints.WEST;
        left.insets = new Insets(6, 5, 6, 16);

        JLabel name = new JLabel(label + ":");
        name.setFont(new Font("SansSerif", Font.BOLD, 12));
        panel.add(name, left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = row;
        right.weightx = 1;
        right.anchor = GridBagConstraints.WEST;
        right.insets = new Insets(6, 5, 6, 5);

        JLabel content = new JLabel(value);
        content.setFont(new Font("SansSerif", Font.PLAIN, 12));
        panel.add(content, right);
    }

    private Book getSelectedBook() {
        if (bookTable == null) {
            return null;
        }
        int viewRow = bookTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = bookTable.convertRowIndexToModel(viewRow);
        return tableModel.getBookAt(modelRow);
    }

    private void selectBook(Book book) {
        if (bookTable == null || book == null) {
            return;
        }
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            if (tableModel.getBookAt(row) == book) {
                int viewRow = bookTable.convertRowIndexToView(row);
                if (viewRow >= 0) {
                    bookTable.setRowSelectionInterval(viewRow, viewRow);
                }
                return;
            }
        }
    }

    private void applySearchFilter() {
        if (tableSorter == null || searchField == null) {
            return;
        }

        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            tableSorter.setRowFilter(null);
        } else {
            tableSorter.setRowFilter(
                    RowFilter.regexFilter("(?i)" + Pattern.quote(query))
            );
        }

        updateInventoryCount();
    }

    private void showInventory() {
        refreshAll();
        cardLayout.show(cards, "INVENTORY");
        if (searchField != null) {
            searchField.requestFocusInWindow();
        }
    }

    private void showHome() {
        refreshAll();
        cardLayout.show(cards, "HOME");
    }

    private void refreshAll() {
        tableModel.setBooks(repository.getBooks());
        updateDashboard();
        updateInventoryCount();
    }

    private void updateDashboard() {
        long totalPages = 0;
        BigDecimal totalValue = BigDecimal.ZERO;

        for (Book book : repository.getBooks()) {
            totalPages += book.getPages();
            totalValue = totalValue.add(book.getPrice());
        }

        if (homeBookCountLabel != null) {
            homeBookCountLabel.setText(String.valueOf(repository.getBooks().size()));
            homePagesLabel.setText(String.valueOf(totalPages));
            homeValueLabel.setText(new DecimalFormat("#,##0.##").format(totalValue));
        }
    }

    private void updateInventoryCount() {
        if (inventoryCountLabel == null || bookTable == null) {
            return;
        }

        int visible = bookTable.getRowCount();
        int total = repository.getBooks().size();
        inventoryCountLabel.setText(
                visible + " of " + total + " book(s)"
        );
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this, message, "Please check", JOptionPane.ERROR_MESSAGE
        );
    }

    private static final class BookTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;

        private final String[] columns = {
                "Book Title", "Category / Type", "Pages", "Price", "Format"
        };
        private List<Book> rows = new ArrayList<>();

        void setBooks(List<Book> books) {
            rows = new ArrayList<>(books);
            fireTableDataChanged();
        }

        Book getBookAt(int row) {
            if (row < 0 || row >= rows.size()) {
                return null;
            }
            return rows.get(row);
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Book book = rows.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return book.getTitle();
                case 1:
                    return book.getCategory();
                case 2:
                    return book.getPages();
                case 3:
                    return book.getPrice().toPlainString();
                case 4:
                    return book.getFormat();
                default:
                    return "";
            }
        }
    }

    private static final class Book {
        private final String title;
        private final String category;
        private final int pages;
        private final BigDecimal price;
        private final String format;

        Book(String title, String category, int pages, BigDecimal price, String format) {
            this.title = title;
            this.category = category;
            this.pages = pages;
            this.price = price;
            this.format = format;
        }

        String getTitle() {
            return title;
        }

        String getCategory() {
            return category;
        }

        int getPages() {
            return pages;
        }

        BigDecimal getPrice() {
            return price;
        }

        String getFormat() {
            return format;
        }
    }

    private static final class LibraryRepository {
        private static final String[] DATA_FILES = {
                "EN.txt", "ETYP.txt", "EPG.txt", "NPR.txt", "NF.txt"
        };

        /*
         * User data must never be written beside the installed application.
         * Keep the original five TXT files, but store them in the current
         * Windows user's LocalAppData directory.
         */
        private static Path dataDirectory() {
            String localAppData = System.getenv("LOCALAPPDATA");
            Path base;

            if (localAppData != null && !localAppData.trim().isEmpty()) {
                base = Paths.get(localAppData);
            } else {
                base = Paths.get(System.getProperty("user.home"), "AppData", "Local");
            }

            return base.resolve("SecureTxtLibrarySystem").toAbsolutePath().normalize();
        }

        private static Path dataPath(String fileName) {
            return dataDirectory().resolve(fileName);
        }

        /*
         * Find legacy files from earlier versions that used relative paths.
         * Candidate locations are read-only migration sources; originals are
         * copied, never deleted. If more than one distinct source is found,
         * stop rather than guessing which library is authoritative.
         */
        private static void migrateLegacyFilesIfNeeded() throws IOException {
            Path targetDirectory = dataDirectory();
            Files.createDirectories(targetDirectory);

            boolean targetHasData = false;
            for (String fileName : DATA_FILES) {
                if (Files.exists(targetDirectory.resolve(fileName))) {
                    targetHasData = true;
                    break;
                }
            }

            // Existing data in the new location always takes precedence.
            // Never merge it with a potentially different legacy library.
            if (targetHasData) {
                return;
            }

            List<Path> candidates = new ArrayList<>();
            addCandidate(candidates, Paths.get("").toAbsolutePath().normalize());
            addCandidate(candidates, Paths.get(System.getProperty("user.home")).toAbsolutePath().normalize());

            try {
                Path appLocation = Paths.get(
                        EncryptedTxtLibraryManager.class.getProtectionDomain()
                                .getCodeSource().getLocation().toURI()
                ).toAbsolutePath().normalize();

                Path appDirectory = Files.isDirectory(appLocation)
                        ? appLocation : appLocation.getParent();

                addCandidate(candidates, appDirectory);
                if (appDirectory != null) {
                    addCandidate(candidates, appDirectory.getParent());
                }
            } catch (URISyntaxException | RuntimeException ignored) {
                // Running from an unusual launcher; other candidates remain usable.
            }

            List<Path> sourcesWithData = new ArrayList<>();
            for (Path candidate : candidates) {
                if (candidate == null || candidate.equals(targetDirectory)) {
                    continue;
                }

                for (String fileName : DATA_FILES) {
                    if (Files.isRegularFile(candidate.resolve(fileName))) {
                        sourcesWithData.add(candidate);
                        break;
                    }
                }
            }

            if (sourcesWithData.isEmpty()) {
                return;
            }

            if (sourcesWithData.size() > 1) {
                throw new IOException(
                        "More than one legacy library location was found. "
                        + "No files were changed. Please keep only the intended "
                        + "library files in one location, then restart. Locations: "
                        + sourcesWithData
                );
            }

            Path sourceDirectory = sourcesWithData.get(0);

            // Copy each existing legacy file without replacing anything.
            // If copying fails, the original files remain untouched.
            for (String fileName : DATA_FILES) {
                Path source = sourceDirectory.resolve(fileName);
                Path target = targetDirectory.resolve(fileName);

                if (Files.isRegularFile(source)) {
                    try {
                        Files.copy(source, target);
                    } catch (java.nio.file.FileAlreadyExistsException ignored) {
                        // Never overwrite a file that appeared during migration.
                    } catch (IOException ex) {
                        throw new IOException(
                                "Could not migrate legacy library file " + fileName
                                + " from " + sourceDirectory
                                + ". The original file was not deleted.", ex
                        );
                    }
                }
            }
        }

        private static void addCandidate(List<Path> candidates, Path candidate) {
            if (candidate != null && !candidates.contains(candidate)) {
                candidates.add(candidate);
            }
        }
        private static final String TEXT_ENCRYPTED_PREFIX = "LMS-TXT-AES-GCM-v1:";
        private static final String ENCRYPTED_PREFIX = "LMS-AES-GCM-v1:";
        private static final int GCM_NONCE_LENGTH = 12;
        private static final int GCM_TAG_LENGTH_BITS = 128;
        private static final int AES_KEY_LENGTH_BITS = 256;

        private final List<Book> books;
        private final int importedCount;

        private LibraryRepository(List<Book> books, int importedCount) {
            this.books = books;
            this.importedCount = importedCount;
        }

        /**
         * Load records from the same five files used by the original application.
         * Plaintext legacy files are transparently read once, then encrypted in place.
         */
        static LibraryRepository load() throws IOException {
            migrateLegacyFilesIfNeeded();

            boolean anyFileExists = false;
            boolean needsEncryption = false;
            for (String fileName : DATA_FILES) {
                Path path = dataPath(fileName);
                if (Files.exists(path)) {
                    anyFileExists = true;
                    String stored = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
                    if (!stored.startsWith(TEXT_ENCRYPTED_PREFIX)) {
                        needsEncryption = true;
                    }
                }
            }

            List<String> titles = readLinesIfPresent("EN.txt");
            List<String> categories = readLinesIfPresent("ETYP.txt");
            List<String> pages = readLinesIfPresent("EPG.txt");
            List<String> prices = readLinesIfPresent("NPR.txt");
            List<String> formats = readLinesIfPresent("NF.txt");

            List<Book> loadedBooks = new ArrayList<>();
            for (int i = 0; i < titles.size(); i++) {
                String title = valueAt(titles, i, "").trim();
                if (title.isEmpty()) {
                    continue;
                }

                String category = valueAt(categories, i, "Unspecified").trim();
                String format = valueAt(formats, i, "Unspecified").trim();
                int pageCount = parseLegacyPages(valueAt(pages, i, "0"));
                BigDecimal price = parseLegacyPrice(valueAt(prices, i, "0"));

                if (category.isEmpty()) category = "Unspecified";
                if (format.isEmpty()) format = "Unspecified";
                loadedBooks.add(new Book(title, category, pageCount, price, format));
            }

            LibraryRepository repository = new LibraryRepository(
                    loadedBooks, needsEncryption ? loadedBooks.size() : 0);

            // First-run migration changes only file contents, never filenames or layout.
            if (anyFileExists && needsEncryption) {
                repository.save();
            }
            return repository;
        }

        List<Book> getBooks() {
            return books;
        }

        int getImportedCount() {
            return importedCount;
        }

        /**
         * Rewrite each original text file with the matching book field, preserving
         * the one-field-per-line layout after decryption.
         */
        void save() throws IOException {
            List<String> titles = new ArrayList<>();
            List<String> categories = new ArrayList<>();
            List<String> pages = new ArrayList<>();
            List<String> prices = new ArrayList<>();
            List<String> formats = new ArrayList<>();

            for (Book book : books) {
                titles.add(book.getTitle());
                categories.add(book.getCategory());
                pages.add(String.valueOf(book.getPages()));
                prices.add(book.getPrice().toPlainString());
                formats.add(book.getFormat());
            }

            List<List<String>> fileLines = Arrays.asList(
                    titles, categories, pages, prices, formats);
            String[] encryptedContents = new String[DATA_FILES.length];
            for (int i = 0; i < DATA_FILES.length; i++) {
                encryptedContents[i] = encryptFileText(joinLines(fileLines.get(i)));
            }
            writeAllFilesSafely(encryptedContents);
        }

        private static String joinLines(List<String> lines) {
            if (lines.isEmpty()) {
                return "";
            }
            return String.join("\n", lines) + "\n";
        }

        /**
         * Encrypt all five files before replacing any target. If a replacement fails,
         * restore the original bytes in memory so the old records are not discarded.
         */
        private static void writeAllFilesSafely(String[] contents) throws IOException {
            Files.createDirectories(dataDirectory());

            Path[] targets = new Path[DATA_FILES.length];
            Path[] temporary = new Path[DATA_FILES.length];
            byte[][] originals = new byte[DATA_FILES.length][];
            boolean[] originallyExisted = new boolean[DATA_FILES.length];
            int replacedCount = 0;

            try {
                for (int i = 0; i < DATA_FILES.length; i++) {
                    targets[i] = dataPath(DATA_FILES[i]);
                    temporary[i] = targets[i].resolveSibling(DATA_FILES[i] + ".tmp");
                    originallyExisted[i] = Files.exists(targets[i]);
                    if (originallyExisted[i]) {
                        originals[i] = Files.readAllBytes(targets[i]);
                    }
                    Files.write(temporary[i], contents[i].getBytes(StandardCharsets.UTF_8),
                            StandardOpenOption.CREATE,
                            StandardOpenOption.TRUNCATE_EXISTING,
                            StandardOpenOption.WRITE);
                }

                for (int i = 0; i < DATA_FILES.length; i++) {
                    moveReplace(temporary[i], targets[i]);
                    replacedCount++;
                }
            } catch (IOException ex) {
                // Roll back files already replaced during this save operation.
                for (int i = 0; i < replacedCount; i++) {
                    try {
                        if (originallyExisted[i]) {
                            Files.write(targets[i], originals[i],
                                    StandardOpenOption.CREATE,
                                    StandardOpenOption.TRUNCATE_EXISTING,
                                    StandardOpenOption.WRITE);
                        } else {
                            Files.deleteIfExists(targets[i]);
                        }
                    } catch (IOException rollbackError) {
                        ex.addSuppressed(rollbackError);
                    }
                }
                throw new IOException("Could not safely update the five encrypted text files. "
                        + "The application attempted to restore the previous files.", ex);
            } finally {
                for (Path temp : temporary) {
                    if (temp != null) {
                        try {
                            Files.deleteIfExists(temp);
                        } catch (IOException ignored) {
                            // A leftover temporary file is not used as application data.
                        }
                    }
                }
            }
        }

        private static void moveReplace(Path source, Path target) throws IOException {
            try {
                Files.move(source, target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }

        private static List<String> readLinesIfPresent(String fileName) throws IOException {
            Path path = dataPath(fileName);
            if (!Files.exists(path)) {
                return Collections.emptyList();
            }

            String storedText = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            String plainText;
            if (storedText.startsWith(TEXT_ENCRYPTED_PREFIX)) {
                String payload = storedText.substring(TEXT_ENCRYPTED_PREFIX.length()).trim();
                plainText = decryptText(payload);
            } else {
                // Original files were regular UTF-8 text, one property per line.
                plainText = storedText;
            }
            return splitLinesLikeReadAllLines(plainText);
        }

        private static List<String> splitLinesLikeReadAllLines(String text) {
            List<String> result = new ArrayList<>();
            if (text == null || text.isEmpty()) {
                return result;
            }

            String[] values = text.split("\\R", -1);
            int length = values.length;
            // Files.readAllLines() does not return an extra empty line for a final newline.
            if (length > 0 && values[length - 1].isEmpty()) {
                length--;
            }
            for (int i = 0; i < length; i++) {
                result.add(values[i]);
            }
            return result;
        }

        private static String encryptFileText(String plainText) throws IOException {
            String encrypted = encryptText(plainText);
            return TEXT_ENCRYPTED_PREFIX + encrypted.substring(ENCRYPTED_PREFIX.length());
        }

        /** AES-256-GCM with a fresh 96-bit nonce for every file write. */
        private static String encryptText(String plainText) throws IOException {
            try {
                SecretKey key = loadOrCreateEncryptionKey(true);
                byte[] nonce = new byte[GCM_NONCE_LENGTH];
                new SecureRandom().nextBytes(nonce);

                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.ENCRYPT_MODE, key,
                        new GCMParameterSpec(GCM_TAG_LENGTH_BITS, nonce));
                byte[] ciphertext = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
                byte[] payload = new byte[nonce.length + ciphertext.length];
                System.arraycopy(nonce, 0, payload, 0, nonce.length);
                System.arraycopy(ciphertext, 0, payload, nonce.length, ciphertext.length);
                return ENCRYPTED_PREFIX + Base64.getEncoder().encodeToString(payload);
            } catch (GeneralSecurityException ex) {
                throw new IOException("Could not encrypt a library text file.", ex);
            }
        }

        private static String decryptText(String encodedPayload) throws IOException {
            try {
                SecretKey key = loadOrCreateEncryptionKey(false);
                byte[] payload = Base64.getDecoder().decode(encodedPayload.trim());
                if (payload.length < GCM_NONCE_LENGTH + 16) {
                    throw new IOException("An encrypted library text file is incomplete.");
                }

                byte[] nonce = Arrays.copyOfRange(payload, 0, GCM_NONCE_LENGTH);
                byte[] ciphertext = Arrays.copyOfRange(payload, GCM_NONCE_LENGTH, payload.length);
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.DECRYPT_MODE, key,
                        new GCMParameterSpec(GCM_TAG_LENGTH_BITS, nonce));
                return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
            } catch (GeneralSecurityException | IllegalArgumentException ex) {
                throw new IOException("A library text file could not be decrypted. "
                        + "The encryption key may be missing or the file may have been changed. "
                        + "The original file was not overwritten.", ex);
            }
        }

        private static SecretKey loadOrCreateEncryptionKey(boolean createIfMissing) throws IOException {
            Path keyFile = Paths.get(System.getProperty("user.home"),
                    ".library_storage", "library_storage.key");

            if (Files.exists(keyFile)) {
                byte[] keyBytes = Files.readAllBytes(keyFile);
                if (keyBytes.length != 32) {
                    throw new IOException("The library encryption key is invalid: " + keyFile);
                }
                return new SecretKeySpec(keyBytes, "AES");
            }

            if (!createIfMissing) {
                throw new IOException("The library encryption key is missing: " + keyFile
                        + ". Restore the key file from backup; the encrypted text files were not changed.");
            }

            try {
                KeyGenerator generator = KeyGenerator.getInstance("AES");
                generator.init(AES_KEY_LENGTH_BITS);
                byte[] keyBytes = generator.generateKey().getEncoded();
                Files.createDirectories(keyFile.getParent());
                try {
                    Files.write(keyFile, keyBytes,
                            StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                } catch (java.nio.file.FileAlreadyExistsException race) {
                    keyBytes = Files.readAllBytes(keyFile);
                }
                if (keyBytes.length != 32) {
                    throw new IOException("Could not create a valid library encryption key.");
                }
                restrictKeyFilePermissions(keyFile);
                return new SecretKeySpec(keyBytes, "AES");
            } catch (GeneralSecurityException ex) {
                throw new IOException("AES encryption is not available in this Java runtime.", ex);
            }
        }

        private static void restrictKeyFilePermissions(Path keyFile) {
            try {
                Set<PosixFilePermission> permissions = EnumSet.of(
                        PosixFilePermission.OWNER_READ,
                        PosixFilePermission.OWNER_WRITE);
                Files.setPosixFilePermissions(keyFile, permissions);
            } catch (IOException | UnsupportedOperationException ignored) {
                // Windows uses the permissions inherited from the current user's profile folder.
            }
        }

        private static String valueAt(List<String> values, int index, String fallback) {
            return index >= 0 && index < values.size() ? values.get(index) : fallback;
        }

        private static int parseLegacyPages(String value) {
            try {
                return Math.max(0, Integer.parseInt(value.trim()));
            } catch (RuntimeException ex) {
                return 0;
            }
        }

        private static BigDecimal parseLegacyPrice(String value) {
            try {
                BigDecimal parsed = new BigDecimal(value.trim().replace(',', '.'));
                return parsed.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : parsed;
            } catch (RuntimeException ex) {
                return BigDecimal.ZERO;
            }
        }
    }
}
