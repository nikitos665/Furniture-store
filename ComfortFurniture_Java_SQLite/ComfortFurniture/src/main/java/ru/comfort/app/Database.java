package ru.comfort.app;
import java.sql.*;
import java.nio.file.*;
import java.io.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public final class Database {
    private static final String URL = "jdbc:sqlite:comfort.db";
    private Database() {}

    public static Connection connect() throws SQLException {
        Connection c = DriverManager.getConnection(URL);
        try (Statement s = c.createStatement()) { s.execute("PRAGMA foreign_keys = ON"); }
        return c;
    }

    public static void initialize() throws Exception {
        try (Connection c = connect(); Statement st = c.createStatement()) {
            String sql;
            try (InputStream in = Database.class.getResourceAsStream("/schema.sql")) {
                if (in == null) throw new FileNotFoundException("Не найден schema.sql");
                sql = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).replaceAll("(?m)--.*$", "");
            }
            for (String part : sql.split(";")) {
                String q = part.trim();
                if (!q.isEmpty()) st.execute(q);
            }
        }
        importIfEmpty();
    }

    private static void importIfEmpty() throws Exception {
        try (Connection c = connect(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM product")) {
            if (rs.next() && rs.getInt(1) > 0) return;
        }
        importWorkbook("/Product_type_import.xlsx", "product_type", 2);
        importWorkbook("/Material_type_import.xlsx", "material_type", 2);
        importWorkbook("/Workshops_import.xlsx", "workshop", 3);
        importProducts();
        importProductWorkshops();
    }

    private static Workbook workbook(String resource) throws Exception {
        InputStream in = Database.class.getResourceAsStream(resource);
        if (in == null) throw new FileNotFoundException("Не найден файл импорта: " + resource);
        return new XSSFWorkbook(in);
    }
    private static String cell(Row row, int i, DataFormatter f) {
        Cell c = row.getCell(i); return c == null ? "" : f.formatCellValue(c).trim();
    }
    private static void importWorkbook(String resource, String table, int cols) throws Exception {
        try (Workbook wb = workbook(resource); Connection c = connect()) {
            Sheet sh = wb.getSheetAt(0); DataFormatter f = new DataFormatter();
            for (int r=1;r<=sh.getLastRowNum();r++) {
                Row row=sh.getRow(r); if(row==null) continue;
                if (table.equals("product_type")) {
                    try(PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO product_type(name,coefficient) VALUES(?,?)")) {
                        p.setString(1,cell(row,0,f)); p.setDouble(2,Double.parseDouble(cell(row,1,f).replace(',','.'))); p.executeUpdate();
                    }
                }
             else if (table.equals("material_type")) {
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT OR IGNORE INTO material_type(name,loss_percent) VALUES(?,?)")) {

                    p.setString(1, cell(row, 0, f));

                    String lossText = cell(row, 1, f).trim();
                    double loss = 0.0;

                    if (!lossText.isEmpty()) {
                        boolean isPercent = lossText.contains("%");

                        lossText = lossText
                                .replace("%", "")
                                .replace(',', '.')
                                .trim();

                        loss = Double.parseDouble(lossText);

                        if (isPercent) {
                            loss /= 100.0;
                        }
                    }

                    p.setDouble(2, loss);
                    p.executeUpdate();
                }



                } else {
                    try(PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO workshop(name,workshop_type,workers_count) VALUES(?,?,?)")) {
                        p.setString(1,cell(row,0,f)); p.setString(2,cell(row,1,f));
                        p.setInt(3,Integer.parseInt(cell(row,2,f))); p.executeUpdate();
                    }
                }
            }
        }
    }
    private static int id(Connection c,String table,String column,String value) throws SQLException {
        try(PreparedStatement p=c.prepareStatement("SELECT "+column+"_id FROM "+table+" WHERE name=?")) {
            p.setString(1,value.trim()); try(ResultSet r=p.executeQuery()){return r.next()?r.getInt(1):-1;}
        }
    }
    private static void importProducts() throws Exception {
        try(Workbook wb=workbook("/Products_import.xlsx"); Connection c=connect()) {
            Sheet sh=wb.getSheetAt(0); DataFormatter f=new DataFormatter();
            for(int i=1;i<=sh.getLastRowNum();i++){
                Row r=sh.getRow(i); if(r==null)continue;
                int type=id(c,"product_type","product_type",cell(r,0,f));
                int material=id(c,"material_type","material_type",cell(r,4,f));
                if(type<0||material<0)continue;
                try(PreparedStatement p=c.prepareStatement("INSERT INTO product(article,product_type_id,name,min_partner_price,material_type_id) VALUES(?,?,?,?,?)")){
                    p.setString(1,cell(r,2,f));p.setInt(2,type);p.setString(3,cell(r,1,f));
                    p.setBigDecimal(4,new java.math.BigDecimal(cell(r,3,f).replace(',','.')));
                    p.setInt(5,material);p.executeUpdate();
                }
            }
        }
    }
    private static void importProductWorkshops() throws Exception {
        try(Workbook wb=workbook("/Product_workshops_import.xlsx"); Connection c=connect()){
            Sheet sh=wb.getSheetAt(0);DataFormatter f=new DataFormatter();
            for(int i=1;i<=sh.getLastRowNum();i++){
                Row r=sh.getRow(i);if(r==null)continue;
                String product=cell(r,0,f).replace('\u00a0',' ').trim();
                String workshop=cell(r,1,f).replace('\u00a0',' ').trim();
                int pid=-1,wid=-1;
                try(PreparedStatement p=c.prepareStatement("SELECT product_id FROM product WHERE TRIM(name)=?")){
                    p.setString(1,product);try(ResultSet x=p.executeQuery()){if(x.next())pid=x.getInt(1);}
                }
                try(PreparedStatement p=c.prepareStatement("SELECT workshop_id FROM workshop WHERE TRIM(name)=?")){
                    p.setString(1,workshop);try(ResultSet x=p.executeQuery()){if(x.next())wid=x.getInt(1);}
                }
                if(pid<0||wid<0)continue;
                try(PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO product_workshop(product_id,workshop_id,production_hours) VALUES(?,?,?)")){
                    p.setInt(1,pid);p.setInt(2,wid);p.setDouble(3,Double.parseDouble(cell(r,2,f).replace(',','.')));p.executeUpdate();
                }
            }
        }
    }
}
