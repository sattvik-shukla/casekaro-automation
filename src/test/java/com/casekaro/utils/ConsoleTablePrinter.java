package com.casekaro.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.casekaro.pages.CartPage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ConsoleTablePrinter {
    private static final Logger LOGGER = LoggerFactory.getLogger(ConsoleTablePrinter.class);
    private static final int MATERIAL_WIDTH = 16;
    private static final int TITLE_WIDTH = 62;
    private static final int PRICE_WIDTH = 10;
    private static final int MIN_LINK_WIDTH = 38;

    private ConsoleTablePrinter() {
    }

    public static void print(List<CartPage.CartItem> items) {
        BigDecimal total = items.stream()
                .map(CartPage.CartItem::price)
                .map(ConsoleTablePrinter::toAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int linkWidth = Math.max(
                MIN_LINK_WIDTH,
                items.stream()
                        .map(CartPage.CartItem::link)
                        .mapToInt(String::length)
                        .max()
                        .orElse("Link".length()));

        String divider = "+"
                + "-".repeat(MATERIAL_WIDTH + 2)
                + "+"
                + "-".repeat(TITLE_WIDTH + 2)
                + "+"
                + "-".repeat(PRICE_WIDTH + 2)
                + "+"
                + "-".repeat(linkWidth + 2)
                + "+";

        StringBuilder table = new StringBuilder();
        table.append(divider).append(System.lineSeparator());
        table.append(row("Material", "Product Title", "Price", "Link", linkWidth)).append(System.lineSeparator());
        table.append(divider).append(System.lineSeparator());

        for (CartPage.CartItem item : items) {
            table.append(row(item.material(), item.title(), item.price(), item.link(), linkWidth))
                    .append(System.lineSeparator());
        }

        table.append(divider).append(System.lineSeparator());
        table.append(row("TOTAL", "", formatAmount(total), "", linkWidth)).append(System.lineSeparator());
        table.append(divider);

        System.out.println(table);
        LOGGER.info(System.lineSeparator() + table);
    }

    private static String row(String material, String title, String price, String link, int linkWidth) {
        return String.format(
                "| %-" + MATERIAL_WIDTH + "." + MATERIAL_WIDTH + "s | %-" + TITLE_WIDTH + "." + TITLE_WIDTH + "s | %-" + PRICE_WIDTH + "." + PRICE_WIDTH + "s | %-" + linkWidth + "s |",
                material,
                title,
                price,
                link);
    }

    private static BigDecimal toAmount(String value) {
        return new BigDecimal(value.replace("\u20B9", "").replace(",", "").trim());
    }

    private static String formatAmount(BigDecimal value) {
        return "\u20B9" + value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
