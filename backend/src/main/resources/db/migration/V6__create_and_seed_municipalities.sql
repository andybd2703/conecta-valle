CREATE TABLE municipalities (
    code VARCHAR(5) PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,

    CONSTRAINT chk_municipality_code
        CHECK (code ~ '^76[0-9]{3}$')
);

-- Source: DANE - DIVIPOLA
INSERT INTO municipalities (code, name)
VALUES
    ('76001', 'Santiago de Cali'),
    ('76020', 'Alcalá'),
    ('76036', 'Andalucía'),
    ('76041', 'Ansermanuevo'),
    ('76054', 'Argelia'),
    ('76100', 'Bolívar'),
    ('76109', 'Buenaventura'),
    ('76111', 'Guadalajara de Buga'),
    ('76113', 'Bugalagrande'),
    ('76122', 'Caicedonia'),
    ('76126', 'Calima'),
    ('76130', 'Candelaria'),
    ('76147', 'Cartago'),
    ('76233', 'Dagua'),
    ('76243', 'El Águila'),
    ('76246', 'El Cairo'),
    ('76248', 'El Cerrito'),
    ('76250', 'El Dovio'),
    ('76275', 'Florida'),
    ('76306', 'Ginebra'),
    ('76318', 'Guacarí'),
    ('76364', 'Jamundí'),
    ('76377', 'La Cumbre'),
    ('76400', 'La Unión'),
    ('76403', 'La Victoria'),
    ('76497', 'Obando'),
    ('76520', 'Palmira'),
    ('76563', 'Pradera'),
    ('76606', 'Restrepo'),
    ('76616', 'Riofrío'),
    ('76622', 'Roldanillo'),
    ('76670', 'San Pedro'),
    ('76736', 'Sevilla'),
    ('76823', 'Toro'),
    ('76828', 'Trujillo'),
    ('76834', 'Tuluá'),
    ('76845', 'Ulloa'),
    ('76863', 'Versalles'),
    ('76869', 'Vijes'),
    ('76890', 'Yotoco'),
    ('76892', 'Yumbo'),
    ('76895', 'Zarzal');
