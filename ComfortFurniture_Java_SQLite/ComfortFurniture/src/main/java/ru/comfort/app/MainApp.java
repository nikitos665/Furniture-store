package ru.comfort.app;

import javafx.application.Application;
import javafx.beans.property.*;
import javafx.collections.*;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.sql.*;
import java.util.Optional;
import javafx.scene.image.Image;


public class MainApp extends Application {

    private final TableView<ProductRow> table = new TableView<>();
    private final ObservableList<ProductRow> rows = FXCollections.observableArrayList();
    private Label status = new Label("Компания «Комфорт»");
    private Stage stage;

    public static void main(String[] args) { launch(args); }
    @Override public void start(Stage primaryStage) throws Exception {
        Database.initialize();
        stage=primaryStage;
        stage.setTitle("Комфорт — продукция компании");
        stage.setMinWidth(980); stage.setMinHeight(620);
        showProducts();
        stage.show();
    }

    private void showProducts() {
        Label heading=new Label("Продукция компании");
        heading.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #243b70;");
        HBox top=new HBox(18); top.setAlignment(Pos.CENTER_LEFT);
        try {
            Image logo=new Image(getClass().getResourceAsStream("/company_logo.png"));
            ImageView iv=new ImageView(logo); iv.setPreserveRatio(true); iv.setFitHeight(66); top.getChildren().add(iv);
        } catch(Exception ignored) {}
        top.getChildren().add(heading);
        configureTable();
        Button add=new Button("Добавить продукцию"); add.setOnAction(e->editProduct(null));
        Button workshops=new Button("Производственные цеха"); workshops.setOnAction(e->showWorkshops());
        Button refresh=new Button("Обновить"); refresh.setOnAction(e->loadProducts());
        HBox actions=new HBox(10,add,workshops,refresh); actions.setAlignment(Pos.CENTER_LEFT);
        VBox root=new VBox(18,top,actions,table,status); root.setPadding(new Insets(22));
        root.setStyle("-fx-background-color: #FFFFFF; -fx-font-family: 'Candara';");
        VBox.setVgrow(table,Priority.ALWAYS);
        Scene scene=new Scene(root);
        stage.setScene(scene);
        loadProducts();
    }
    private void configureTable() {
        table.getColumns().clear(); table.setItems(rows); table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        addCol("Артикул","article",110); addCol("Тип продукции","type",120);
        addCol("Наименование","name",260); addCol("Мин. стоимость, ₽","price",140);
        addCol("Основной материал","material",170); addCol("Время, ч","hours",100);
        table.setRowFactory(tv->{TableRow<ProductRow> row=new TableRow<>();row.setOnMouseClicked(e->{if(e.getClickCount()==2&&!row.isEmpty())editProduct(row.getItem());});return row;});
    }
    private void addCol(String title,String key,double width) {
        TableColumn<ProductRow,String> c=new TableColumn<>(title); c.setPrefWidth(width);
        c.setCellValueFactory(v->new SimpleStringProperty(switch(key){
            case "article"->v.getValue().article;case "type"->v.getValue().type;case "name"->v.getValue().name;
            case "price"->String.format(java.util.Locale.forLanguageTag("ru-RU"),"%.2f",v.getValue().price);
            case "material"->v.getValue().material;default->Integer.toString(v.getValue().hours);
        }));table.getColumns().add(c);
    }
    private void loadProducts() {
        rows.clear();
        String q="SELECT product_id,article,product_type,product_name,min_partner_price,material_name,production_time_hours FROM product_list_view ORDER BY product_name";
        try(Connection c=Database.connect();Statement s=c.createStatement();ResultSet r=s.executeQuery(q)){
            while(r.next())rows.add(new ProductRow(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getDouble(5),r.getString(6),r.getInt(7)));
            status.setText("Загружено записей: "+rows.size()+"  |  Двойной щелчок по строке — редактирование");
        }catch(SQLException ex){error("Не удалось загрузить продукцию",ex);}
    }
    private void editProduct(ProductRow product) {
        Dialog<ButtonType> d=new Dialog<>();d.setTitle(product==null?"Добавление продукции":"Редактирование продукции");
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
        TextField article=new TextField(),name=new TextField(),price=new TextField();
        ComboBox<Lookup> type=new ComboBox<>(),material=new ComboBox<>();
        try(Connection c=Database.connect();Statement s=c.createStatement()){
            ResultSet r=s.executeQuery("SELECT product_type_id,name FROM product_type ORDER BY name");
            while(r.next())type.getItems().add(new Lookup(r.getInt(1),r.getString(2)));r.close();
            r=s.executeQuery("SELECT material_type_id,name FROM material_type ORDER BY name");
            while(r.next())material.getItems().add(new Lookup(r.getInt(1),r.getString(2)));
        }catch(SQLException ex){error("Не удалось загрузить справочники",ex);return;}
        if(product!=null){
            article.setText(product.article);name.setText(product.name);price.setText(String.format(java.util.Locale.US,"%.2f",product.price));
            type.getItems().stream().filter(x->x.name.equals(product.type)).findFirst().ifPresent(type::setValue);
            material.getItems().stream().filter(x->x.name.equals(product.material)).findFirst().ifPresent(material::setValue);
        }
        GridPane grid=new GridPane();grid.setHgap(12);grid.setVgap(12);grid.setPadding(new Insets(12));
        addField(grid,0,"Артикул",article);addField(grid,1,"Тип продукции",type);addField(grid,2,"Наименование",name);
        addField(grid,3,"Минимальная стоимость для партнера",price);addField(grid,4,"Основной материал",material);
        d.getDialogPane().setContent(grid);
        d.setResultConverter(b->b);
        Optional<ButtonType> result=d.showAndWait();
        if(result.isEmpty()||result.get()!=ButtonType.OK)return;
        try{
            if(article.getText().isBlank()||name.getText().isBlank()||type.getValue()==null||material.getValue()==null)throw new IllegalArgumentException("Заполните все поля и выберите тип продукции и материал.");
            double amount=Double.parseDouble(price.getText().replace(',','.'));
            if(amount<0||!Double.isFinite(amount))throw new IllegalArgumentException("Стоимость не может быть отрицательной.");
            try(Connection c=Database.connect()){
                String sql=product==null?"INSERT INTO product(article,product_type_id,name,min_partner_price,material_type_id) VALUES(?,?,?,?,?)":
                    "UPDATE product SET article=?,product_type_id=?,name=?,min_partner_price=?,material_type_id=? WHERE product_id=?";
                try(PreparedStatement p=c.prepareStatement(sql)){
                    p.setString(1,article.getText().trim());p.setInt(2,type.getValue().id);p.setString(3,name.getText().trim());
                    p.setBigDecimal(4,new java.math.BigDecimal(String.format(java.util.Locale.US,"%.2f",amount)));p.setInt(5,material.getValue().id);
                    if(product!=null)p.setInt(6,product.id);p.executeUpdate();
                }
            }
            loadProducts();
        }catch(NumberFormatException ex){alert("Ошибка ввода","Введите корректную стоимость, например 12500.50.");}
        catch(Exception ex){alert("Ошибка сохранения",ex.getMessage());}
    }
    private void addField(GridPane g,int row,String label,javafx.scene.Node field){g.add(new Label(label),0,row);g.add(field,1,row);if(field instanceof Control c)c.setPrefWidth(330);}
    private void showWorkshops() {
        ProductRow selected=table.getSelectionModel().getSelectedItem();
        if(selected==null){alert("Выберите продукцию","Выберите строку продукции, затем нажмите «Производственные цеха».");return;}
        Stage w=new Stage();w.initOwner(stage);w.setTitle("Производственные цеха — "+selected.name);
        TableView<WorkshopRow> t=new TableView<>();ObservableList<WorkshopRow> data=FXCollections.observableArrayList();
        String q="SELECT w.name,w.workers_count,pw.production_hours FROM product_workshop pw JOIN workshop w ON w.workshop_id=pw.workshop_id WHERE pw.product_id=? ORDER BY w.name";
        try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement(q)){
            p.setInt(1,selected.id);try(ResultSet r=p.executeQuery()){while(r.next())data.add(new WorkshopRow(r.getString(1),r.getInt(2),r.getDouble(3)));}
        }catch(SQLException ex){error("Не удалось получить цеха",ex);}
        TableColumn<WorkshopRow,String> a=new TableColumn<>("Название цеха");a.setCellValueFactory(v->new SimpleStringProperty(v.getValue().name));a.setPrefWidth(500);
        TableColumn<WorkshopRow,String> b=new TableColumn<>("Количество человек");b.setCellValueFactory(v->new SimpleStringProperty(""+v.getValue().workers));b.setPrefWidth(170);
        TableColumn<WorkshopRow,String> h=new TableColumn<>("Время, ч");h.setCellValueFactory(v->new SimpleStringProperty(""+v.getValue().hours));h.setPrefWidth(120);
        t.getColumns().addAll(a,b,h);t.setItems(data);t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        Label total=new Label("Суммарное время: "+selected.hours+" ч");
        VBox box=new VBox(14,new Label(selected.name),t,total);box.setPadding(new Insets(20));VBox.setVgrow(t,Priority.ALWAYS);
        box.setStyle("-fx-font-family: 'Candara'; -fx-background-color: white;");
        w.setScene(new Scene(box,820,500));w.show();
    }
    private void error(String title,Exception ex){alert(title,ex.getMessage()==null?ex.toString():ex.getMessage());}
    private void alert(String title,String message){Alert a=new Alert(Alert.AlertType.ERROR,message,ButtonType.OK);a.setTitle(title);a.setHeaderText(title);a.showAndWait();}
    private static class Lookup {int id;String name;Lookup(int i,String n){id=i;name=n;}public String toString(){return name;}}
    private static class ProductRow {int id;String article,type,name,material;double price;int hours;ProductRow(int i,String a,String t,String n,double p,String m,int h){id=i;article=a;type=t;name=n;price=p;material=m;hours=h;}}
    private static class WorkshopRow {String name;int workers;double hours;WorkshopRow(String n,int w,double h){name=n;workers=w;hours=h;}}
}
