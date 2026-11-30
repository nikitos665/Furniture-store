package ru.comfort.app;

import java.sql.*;

/**
 * Расчет целого количества сырья с учетом коэффициента продукции и потерь материала.
 */
public final class RawMaterialCalculator {
    private RawMaterialCalculator() {}

    /**
     * @return количество сырья, округленное вверх; -1 при некорректных данных
     */
    public static int calculate(int productTypeId, int materialTypeId, int productQuantity,
                                double parameterOne, double parameterTwo) {
        if (productTypeId <= 0 || materialTypeId <= 0 || productQuantity <= 0
                || !Double.isFinite(parameterOne) || !Double.isFinite(parameterTwo)
                || parameterOne <= 0 || parameterTwo <= 0) return -1;

        String sql = """
            SELECT pt.coefficient, mt.loss_percent
            FROM product_type pt, material_type mt
            WHERE pt.product_type_id = ? AND mt.material_type_id = ?
            """;
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, productTypeId);
            statement.setInt(2, materialTypeId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return -1;
                double coefficient = result.getDouble("coefficient");
                double lossPercent = result.getDouble("loss_percent");
                double rawAmount = parameterOne * parameterTwo * coefficient
                        * productQuantity * (1.0 + lossPercent);
                if (!Double.isFinite(rawAmount) || rawAmount > Integer.MAX_VALUE) return -1;
                return (int) Math.ceil(rawAmount);
            }
        } catch (SQLException exception) {
            return -1;
        }
    }
}
