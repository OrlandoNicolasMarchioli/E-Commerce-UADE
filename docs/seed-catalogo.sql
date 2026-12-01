-- Datos de ejemplo para el catálogo (categorías, productos e imágenes).
-- Son los mismos que usaba el front cuando leía de /public/data.
--
-- Cómo usarlo (MySQL Workbench):
--   1. Registrate en el front, así existe al menos un usuario.
--   2. Cambiá el email de abajo por el tuyo: ese usuario queda como vendedor.
--   3. Ejecutá todo el script con el rayo ⚡.
--
-- INSERT IGNORE: si algo ya existe (mismo id o mismo nombre de categoría)
-- se saltea, así que se puede ejecutar más de una vez sin error.

USE ecommerce_db3;

SET @vendedor = (SELECT id FROM users WHERE email = 'TU_EMAIL@ejemplo.com');

-- Si este SELECT devuelve NULL, el email no coincide con ningún usuario.
SELECT @vendedor AS id_del_vendedor;

INSERT IGNORE INTO categories (category_id, category_name) VALUES
  (1, 'Tecnología'),
  (2, 'Librería'),
  (3, 'Accesorios'),
  (4, 'Clases y cursos'),
  (5, 'Material de estudio');

INSERT IGNORE INTO products
  (product_id, name, description, price, type, stock, minutes_duration, attendance_type, category_id, publisher_id)
SELECT * FROM (
  SELECT 1 AS product_id, 'Notebook Lenovo IdeaPad 15"' AS name, 'Notebook de 15 pulgadas, 16 GB de RAM y SSD de 512 GB. Ideal para cursar y programar.' AS description, 950000.0 AS price, 'PHYSICAL' AS type, 10 AS stock, NULL AS minutes_duration, NULL AS attendance_type, 1 AS category_id, @vendedor AS publisher_id
  UNION ALL SELECT 2, 'Cuaderno Rivadavia A4 rayado', 'Cuaderno A4 tapa dura, 84 hojas rayadas.', 1000.0, 'PHYSICAL', 120, NULL, NULL, 2, @vendedor
  UNION ALL SELECT 3, 'Calculadora científica Casio fx-82', 'Calculadora científica con 240 funciones, permitida en parciales.', 28500.0, 'PHYSICAL', 35, NULL, NULL, 1, @vendedor
  UNION ALL SELECT 4, 'Mochila porta notebook', 'Mochila con compartimento acolchado para notebook de hasta 15,6 pulgadas.', 32000.0, 'PHYSICAL', 0, NULL, NULL, 3, @vendedor
  UNION ALL SELECT 5, 'Pack de lapiceras BIC x12', 'Caja de 12 lapiceras BIC Cristal azules, trazo medio.', 3800.0, 'PHYSICAL', 200, NULL, NULL, 2, @vendedor
  UNION ALL SELECT 6, 'Clases particulares de Análisis Matemático', 'Clases individuales de Análisis Matemático I y II con un estudiante avanzado.', 12000.0, 'SERVICE', NULL, 60, 'VIRTUAL', 4, @vendedor
  UNION ALL SELECT 7, 'Curso de Introducción a SQL', 'Curso intensivo de consultas, joins y modelado básico de datos.', 45000.0, 'SERVICE', NULL, 480, 'PRESENCIAL', 4, @vendedor
  UNION ALL SELECT 8, 'Resaltadores Stabilo x6', 'Set de 6 resaltadores Stabilo Boss en colores surtidos.', 7200.0, 'PHYSICAL', 8, NULL, NULL, 2, @vendedor
  UNION ALL SELECT 9, 'Apunte de Probabilidad y Estadística', 'Apunte impreso y anillado con teoría y guía de ejercicios resueltos.', 9500.0, 'PHYSICAL', 40, NULL, NULL, 5, @vendedor
  UNION ALL SELECT 10, 'Tutoría de Programación en Java', 'Tutoría personalizada sobre POO, colecciones y Spring Boot.', 18000.0, 'SERVICE', NULL, 90, 'VIRTUAL', 4, @vendedor
  UNION ALL SELECT 11, 'Auriculares Bluetooth con micrófono', 'Auriculares inalámbricos con cancelación de ruido y 20 horas de batería.', 54000.0, 'PHYSICAL', 15, NULL, NULL, 1, @vendedor
  UNION ALL SELECT 12, 'Agenda universitaria 2027', 'Agenda semanal con calendario académico y espacio para notas.', 6800.0, 'PHYSICAL', 60, NULL, NULL, 2, @vendedor
) AS datos
WHERE @vendedor IS NOT NULL;

INSERT IGNORE INTO product_images (id, url, image_order, product_id) VALUES
  (1, 'https://placehold.co/800x800/E8EEF7/002D62?text=Notebook+Lenovo+1', 1, 1),
  (2, 'https://placehold.co/800x800/E8EEF7/002D62?text=Notebook+Lenovo+2', 2, 1),
  (3, 'https://placehold.co/800x800/E8EEF7/002D62?text=Notebook+Lenovo+3', 3, 1),
  (4, 'https://placehold.co/800x800/E8EEF7/002D62?text=Cuaderno+Rivadavia+1', 1, 2),
  (5, 'https://placehold.co/800x800/E8EEF7/002D62?text=Cuaderno+Rivadavia+2', 2, 2),
  (6, 'https://placehold.co/800x800/E8EEF7/002D62?text=Clase+particular+1', 1, 3);

-- Para revisar lo cargado:
SELECT product_id, name, stock, category_id, publisher_id FROM products ORDER BY name;
