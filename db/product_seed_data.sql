USE cmpe343;

-- Run this script after the demo seller has been added.
INSERT INTO products (
    seller_id,
    name,
    category,
    unit_price,
    vat_percent,
    stock_quantity,
    product_condition,
    is_active
)
SELECT
    seller.id,
    seed.name,
    seed.category,
    seed.unit_price,
    20.00,
    seed.stock_quantity,
    'NEW',
    TRUE
FROM users AS seller
CROSS JOIN (
    SELECT 'Ahşap Çalışma Masası' AS name, 'HOME_AND_FURNITURE' AS category, 3200.00 AS unit_price, 8 AS stock_quantity
    UNION ALL SELECT 'Ergonomik Ofis Sandalyesi', 'HOME_AND_FURNITURE', 2800.00, 10
    UNION ALL SELECT 'Beş Raflı Kitaplık', 'HOME_AND_FURNITURE', 1900.00, 7
    UNION ALL SELECT 'Komodin', 'HOME_AND_FURNITURE', 900.00, 12
    UNION ALL SELECT 'Üçlü Koltuk', 'HOME_AND_FURNITURE', 12900.00, 3
    UNION ALL SELECT 'Yemek Masası', 'HOME_AND_FURNITURE', 6500.00, 4
    UNION ALL SELECT 'Orta Sehpa', 'HOME_AND_FURNITURE', 1700.00, 9
    UNION ALL SELECT 'Üç Kapılı Gardırop', 'HOME_AND_FURNITURE', 8900.00, 2
    UNION ALL SELECT 'TV Ünitesi', 'HOME_AND_FURNITURE', 4200.00, 5
    UNION ALL SELECT 'Lambader', 'HOME_AND_FURNITURE', 1200.00, 11
    UNION ALL SELECT 'Duvar Rafı', 'HOME_AND_FURNITURE', 650.00, 15
    UNION ALL SELECT 'Yatak Başlığı', 'HOME_AND_FURNITURE', 2500.00, 6
    UNION ALL SELECT 'Çekmeceli Şifonyer', 'HOME_AND_FURNITURE', 3700.00, 4
    UNION ALL SELECT 'Salon Halısı', 'HOME_AND_FURNITURE', 2400.00, 8
    UNION ALL SELECT 'Masa Lambası', 'HOME_AND_FURNITURE', 750.00, 13

    UNION ALL SELECT 'Çizgili Defter', 'STATIONERY_AND_OFFICE', 90.00, 30
    UNION ALL SELECT 'Tükenmez Kalem Seti', 'STATIONERY_AND_OFFICE', 160.00, 24
    UNION ALL SELECT 'Kurşun Kalem Seti', 'STATIONERY_AND_OFFICE', 110.00, 20
    UNION ALL SELECT 'Renkli Kalem Seti', 'STATIONERY_AND_OFFICE', 220.00, 16
    UNION ALL SELECT 'Zımba Makinesi', 'STATIONERY_AND_OFFICE', 180.00, 12
    UNION ALL SELECT 'Yapışkan Not Kağıdı', 'STATIONERY_AND_OFFICE', 75.00, 28
    UNION ALL SELECT 'A4 Fotokopi Kağıdı', 'STATIONERY_AND_OFFICE', 240.00, 18
    UNION ALL SELECT 'Tahta Kalemi Seti', 'STATIONERY_AND_OFFICE', 150.00, 15
    UNION ALL SELECT 'Spiralli Not Defteri', 'STATIONERY_AND_OFFICE', 130.00, 22
    UNION ALL SELECT 'Masaüstü Düzenleyici', 'STATIONERY_AND_OFFICE', 320.00, 9
    UNION ALL SELECT 'Makas', 'STATIONERY_AND_OFFICE', 95.00, 14
    UNION ALL SELECT 'Otuz Santimetre Cetvel', 'STATIONERY_AND_OFFICE', 50.00, 25
    UNION ALL SELECT 'Fosforlu Kalem Seti', 'STATIONERY_AND_OFFICE', 140.00, 19
    UNION ALL SELECT 'Dosya Klasörü', 'STATIONERY_AND_OFFICE', 85.00, 17
    UNION ALL SELECT 'Masa Hesap Makinesi', 'STATIONERY_AND_OFFICE', 390.00, 6

    UNION ALL SELECT 'Kablosuz Mouse', 'ELECTRONICS', 450.00, 12
    UNION ALL SELECT 'Mekanik Klavye', 'ELECTRONICS', 1850.00, 5
    UNION ALL SELECT 'Kablosuz Kulaklık', 'ELECTRONICS', 1250.00, 8
    UNION ALL SELECT 'USB-C Şarj Kablosu', 'ELECTRONICS', 220.00, 20
    UNION ALL SELECT '24 İnç Monitör', 'ELECTRONICS', 5500.00, 4
    UNION ALL SELECT 'Taşınabilir SSD', 'ELECTRONICS', 3200.00, 6
    UNION ALL SELECT 'HD Web Kamerası', 'ELECTRONICS', 1600.00, 7
    UNION ALL SELECT 'Bluetooth Hoparlör', 'ELECTRONICS', 1100.00, 9
    UNION ALL SELECT 'USB-C Hub', 'ELECTRONICS', 780.00, 10
    UNION ALL SELECT 'Powerbank 20000 mAh', 'ELECTRONICS', 950.00, 11
    UNION ALL SELECT 'Hızlı Şarj Adaptörü', 'ELECTRONICS', 650.00, 14
    UNION ALL SELECT 'Wi-Fi Router', 'ELECTRONICS', 2100.00, 3
    UNION ALL SELECT 'Akıllı Saat', 'ELECTRONICS', 2700.00, 5
    UNION ALL SELECT 'Dizüstü Bilgisayar', 'ELECTRONICS', 29500.00, 2
    UNION ALL SELECT 'Masaüstü Mikrofon', 'ELECTRONICS', 1700.00, 6
) AS seed
WHERE seller.username = 'sell'
  AND seller.role = 'SELLER';