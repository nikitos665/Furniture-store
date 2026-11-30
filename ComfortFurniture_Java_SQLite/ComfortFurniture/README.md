# Комфорт — система учета продукции

Учебный проект по четырем модулям задания. Стек: Java 17, JavaFX 21, SQLite, JDBC, Apache POI.

## Реализовано

- SQLite-схема в третьей нормальной форме: тип продукции, тип материала, цех, продукция, связь продукции с цехами.
- Первичные и внешние ключи, ограничения и индексы.
- Первичный импорт пяти предоставленных Excel-файлов через Apache POI.
- Список продукции, добавление и редактирование (двойной щелчок по строке).
- Просмотр цехов выбранной продукции, числа работников и времени в каждом цехе.

## Важные файлы

- `src/main/resources/schema.sql` — SQL-скрипт создания БД.
- `src/main/java/ru/comfort/app/Database.java` — подключение, создание таблиц и импорт.
- `src/main/java/ru/comfort/app/MainApp.java` — интерфейс.
- `src/main/java/ru/comfort/app/RawMaterialCalculator.java` — метод расчета сырья.
- `src/main/resources/*_import.xlsx` — исходные таблицы заказчика.

# Окна

## Главное окно

 <img width="1446" height="924" alt="image" src="https://github.com/user-attachments/assets/8ecc2cdb-c82d-4e47-859f-60d463462d15" />
 
## Окно редактирования

<img width="879" height="414" alt="image" src="https://github.com/user-attachments/assets/e705a06e-728b-4e38-ab53-855375bd844c" />

## Окно добавления

<img width="880" height="416" alt="image" src="https://github.com/user-attachments/assets/c6efc105-7390-45c7-806c-ba6eca3c4947" />

## Окно цеха

<img width="1220" height="764" alt="image" src="https://github.com/user-attachments/assets/5523eb48-b966-4c8b-853a-b90ed477a183" />


 


