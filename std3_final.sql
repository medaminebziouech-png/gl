DROP DATABASE IF EXISTS stade_db;
CREATE DATABASE stade_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;
USE stade_db;
-- 1. UTILISATEUR
CREATE TABLE utilisateur (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(50) NOT NULL,
    prenom VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    mot_de_passe_hash VARCHAR(255) NOT NULL, 
    telephone VARCHAR(20),
    role ENUM('CLIENT','AGENT','ADMIN') NOT NULL DEFAULT 'CLIENT',
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. TERRAIN
CREATE TABLE terrain (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(60) NOT NULL UNIQUE,
    type VARCHAR(30) NOT NULL,
    capacite INT NOT NULL,
    heure_ouverture TIME NOT NULL,
    heure_fermeture TIME NOT NULL,
    duree_creneau INT NOT NULL DEFAULT 60,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_terrain_capacite CHECK (capacite > 0),
    CONSTRAINT chk_terrain_horaires CHECK (heure_fermeture > heure_ouverture),
    CONSTRAINT chk_terrain_duree CHECK (duree_creneau IN (60, 90))
) ENGINE=InnoDB;

-- 3. TARIF
CREATE TABLE tarif (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_terrain INT NOT NULL,
    type_jour ENUM('SEMAINE','WEEKEND') NOT NULL,
    tranche ENUM('JOUR','SOIR') NOT NULL,
    prix DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_tarif_terrain FOREIGN KEY (id_terrain)
        REFERENCES terrain(id) ON DELETE RESTRICT,
    CONSTRAINT uq_tarif UNIQUE (id_terrain, type_jour, tranche),
    CONSTRAINT chk_tarif_prix CHECK (prix > 0)
) ENGINE=InnoDB;

-- 4. PARAMETRE (regles de gestion modifiables ; table de configuration sans lien)
CREATE TABLE parametre (
    cle VARCHAR(50) PRIMARY KEY,
    valeur VARCHAR(50) NOT NULL,
    description VARCHAR(150)
) ENGINE=InnoDB;

-- 5. CRENEAU
CREATE TABLE creneau (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_terrain INT NOT NULL,
    date_creneau DATE NOT NULL,
    heure_debut TIME NOT NULL,
    heure_fin TIME NOT NULL,
    statut ENUM('DISPONIBLE','VERROUILLE','RESERVE','BLOQUE')
        NOT NULL DEFAULT 'DISPONIBLE',
    verrou_jusqua DATETIME NULL,
    CONSTRAINT fk_creneau_terrain FOREIGN KEY (id_terrain)
        REFERENCES terrain(id) ON DELETE RESTRICT,
    CONSTRAINT uq_creneau UNIQUE (id_terrain, date_creneau, heure_debut),
    CONSTRAINT chk_creneau_heures CHECK (heure_fin > heure_debut),
    INDEX idx_creneau_recherche (id_terrain, date_creneau, statut)
) ENGINE=InnoDB;

-- 6. RESERVATION
CREATE TABLE reservation (
    id INT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(12) UNIQUE NULL,       
    id_client INT NOT NULL,
    id_creneau INT NOT NULL,
    statut ENUM('EN_ATTENTE','CONFIRMEE','ANNULEE','EXPIREE','TERMINEE')
        NOT NULL DEFAULT 'EN_ATTENTE',
    montant_total DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    arrivee_validee BOOLEAN NOT NULL DEFAULT FALSE,   -- check-in du client (BF-28)
    cree_par INT NULL,                                -- agent/admin si reservation par telephone (BF-25)

    -- Filet de securite RG-01 : un creneau ne peut avoir qu'une seule
    -- reservation active (EN_ATTENTE ou CONFIRMEE). NULL = non active.
    creneau_actif INT GENERATED ALWAYS AS (
        CASE WHEN statut IN ('EN_ATTENTE','CONFIRMEE') THEN id_creneau ELSE NULL END
    ) STORED,

    CONSTRAINT fk_reservation_client FOREIGN KEY (id_client)
        REFERENCES utilisateur(id) ON DELETE RESTRICT,
    CONSTRAINT fk_reservation_creneau FOREIGN KEY (id_creneau)
        REFERENCES creneau(id) ON DELETE RESTRICT,
    CONSTRAINT fk_reservation_cree_par FOREIGN KEY (cree_par)
        REFERENCES utilisateur(id) ON DELETE RESTRICT,
    CONSTRAINT uq_reservation_creneau_actif UNIQUE (creneau_actif),
    CONSTRAINT chk_reservation_montant CHECK (montant_total >= 0),
    INDEX idx_reservation_client (id_client),
    INDEX idx_reservation_statut (statut),
    INDEX idx_reservation_creneau (id_creneau)
) ENGINE=InnoDB;

-- 7. OPTION PAYANTE
CREATE TABLE option_payante (
    id INT AUTO_INCREMENT PRIMARY KEY,
    libelle VARCHAR(60) NOT NULL UNIQUE,
    prix DECIMAL(10,2) NOT NULL,
    CONSTRAINT chk_option_prix CHECK (prix >= 0)
) ENGINE=InnoDB;
-- 8. RESERVATION_OPTION (association plusieurs-a-plusieurs)
CREATE TABLE reservation_option (
    id_reservation INT NOT NULL,
    id_option INT NOT NULL,
    quantite INT NOT NULL DEFAULT 1,
    prix_unitaire DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (id_reservation, id_option),
    CONSTRAINT fk_ro_reservation FOREIGN KEY (id_reservation)
        REFERENCES reservation(id) ON DELETE CASCADE,
    CONSTRAINT fk_ro_option FOREIGN KEY (id_option)
        REFERENCES option_payante(id) ON DELETE RESTRICT,
    CONSTRAINT chk_ro_quantite CHECK (quantite > 0),
    CONSTRAINT chk_ro_prix CHECK (prix_unitaire >= 0)
) ENGINE=InnoDB;
-- 9. PAIEMENT
CREATE TABLE paiement (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_reservation INT NOT NULL,
    montant DECIMAL(10,2) NOT NULL,
    mode ENUM('CARTE','ESPECES') NOT NULL,
    statut ENUM('REUSSI','ECHOUE','REMBOURSE') NOT NULL,
    date_paiement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_paiement_reservation FOREIGN KEY (id_reservation)
        REFERENCES reservation(id) ON DELETE RESTRICT,
    CONSTRAINT chk_paiement_montant CHECK (montant >= 0),
    INDEX idx_paiement_reservation (id_reservation)
) ENGINE=InnoDB;
-- 10. ANNULATION
CREATE TABLE annulation (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_reservation INT NOT NULL UNIQUE, 
    date_annulation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motif VARCHAR(255),
    par_stade BOOLEAN NOT NULL DEFAULT FALSE,   -- TRUE = decision du stade (RG-08)
    montant_rembourse DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT fk_annulation_reservation FOREIGN KEY (id_reservation)
        REFERENCES reservation(id) ON DELETE RESTRICT,
    CONSTRAINT chk_annulation_montant CHECK (montant_rembourse >= 0)
) ENGINE=InnoDB;

-- 11. NOTIFICATION
CREATE TABLE notification (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_utilisateur INT NOT NULL,
    message VARCHAR(255) NOT NULL,
    lue BOOLEAN NOT NULL DEFAULT FALSE,
    date_envoi DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_utilisateur FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateur(id) ON DELETE CASCADE,
    INDEX idx_notification_utilisateur (id_utilisateur, lue)
) ENGINE=InnoDB;

-- 12. JOURNAL (tracabilite : annulation, remboursement, blocage de compte)
CREATE TABLE journal (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_utilisateur INT NULL,    -- auteur de l'action
    action VARCHAR(50) NOT NULL,
    details VARCHAR(255),
    date_action DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_journal_utilisateur FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateur(id) ON DELETE SET NULL,
    INDEX idx_journal_action (action, date_action)
) ENGINE=InnoDB;

-- ============================================================
-- DEMONSTRATION
-- (identifiants de connexion : voir le manuel d'utilisation)
-- Format des hashes : sel(hex):SHA-256(sel + mot de passe), cf. PasswordUtil
-- ============================================================

INSERT INTO utilisateur (nom, prenom, email, mot_de_passe_hash, telephone, role) VALUES
('Admin',    'Principal', 'admin@stade.tn',  'b00691f74a426d4c5d3e9370908fc534:c22ec01f8cce056d7fe76573ba8dcdd5c626d6f9a9de2a76cd0c8443eaf934ff', '22111222', 'ADMIN'),
('Trabelsi', 'Sami',      'sami@mail.com',   'c770b2c9815621b5700095c99c014e61:7297fb9e91843759bf6ebe95d775f79d5e7be47093e506e320235c97f1148c96', '22111223', 'CLIENT'),
('Gharbi',   'Karim',     'karim@mail.com',  '898be1311c08f0cc47e548397e4bc1d4:64a1032f8776f0f19664abef285cf9467b259c33b181c9aff75cb20dcf8c8e86', '55333444', 'CLIENT'),
('Agent',    'Accueil',   'agent@stade.tn',  '5c7745fe6e10e3f46557b0d2fc0160e7:8b22a0a41248a7bbd6cc7d6d8ff63aaa07d0e2c309c16762cd2da279756c813c', '22111224', 'AGENT');

INSERT INTO terrain (nom, type, capacite, heure_ouverture, heure_fermeture, duree_creneau) VALUES
('Terrain Synthetique 1', 'GAZON_SYNTHETIQUE', 22, '08:00:00', '23:00:00', 60),
('Terrain Naturel 1',     'GAZON_NATUREL',     22, '08:00:00', '22:00:00', 60),
('Terrain 7 contre 7',    'GAZON_SYNTHETIQUE', 14, '09:00:00', '23:00:00', 60);

INSERT INTO tarif (id_terrain, type_jour, tranche, prix) VALUES
(1, 'SEMAINE', 'JOUR',  60.00), (1, 'SEMAINE', 'SOIR',  80.00),
(1, 'WEEKEND', 'JOUR',  80.00), (1, 'WEEKEND', 'SOIR', 100.00),
(2, 'SEMAINE', 'JOUR', 100.00), (2, 'SEMAINE', 'SOIR', 130.00),
(2, 'WEEKEND', 'JOUR', 130.00), (2, 'WEEKEND', 'SOIR', 160.00),
(3, 'SEMAINE', 'JOUR',  50.00), (3, 'SEMAINE', 'SOIR',  70.00),
(3, 'WEEKEND', 'JOUR',  70.00), (3, 'WEEKEND', 'SOIR',  90.00);

INSERT INTO option_payante (libelle, prix) VALUES
('Eclairage nocturne', 30.00),
('Arbitre',            25.00),
('Vestiaires',         15.00),
('Ballons (lot de 5)', 10.00);

INSERT INTO parametre (cle, valeur, description) VALUES
('DUREE_VERROU_MIN',         '10', 'Duree du verrouillage d''un creneau en minutes (RG-07)'),
('REMB_TOTAL_HEURES',        '24', 'Delai minimum pour un remboursement de 100 % (RG-04)'),
('REMB_PARTIEL_HEURES',      '6',  'Delai minimum pour un remboursement partiel (RG-05)'),
('REMB_PARTIEL_TAUX',        '50', 'Taux du remboursement partiel en % (RG-05)'),
('MAX_RESERVATIONS_ACTIVES', '3',  'Reservations actives max par client (RG-10)'),
('RESERVATION_MAX_JOURS',    '30', 'Reservation possible jusqu''a N jours a l''avance (RG-03)'),
('RESERVATION_MIN_HEURES',   '2',  'Reservation au plus tard N heures avant le debut (RG-03)'),
('HEURE_DEBUT_SOIR',         '18', 'Heure a partir de laquelle la tranche est SOIR (RG-09)');

INSERT INTO notification (id_utilisateur, message) VALUES
(2, 'Bienvenue dans notre application de reservation !'),
(3, 'Bienvenue dans notre application de reservation !');

-- Creneaux de demonstration (05/12/2026 = samedi, 06/12/2026 = dimanche)
-- Ids : 1 = T1 sam 18h, 2 = T1 sam 19h, 3 = T1 sam 20h, 4 = T1 dim 10h,
--       5 = T1 dim 11h, 6 = T2 sam 18h, 7 = T2 sam 19h, 8 = T3 dim 10h
INSERT INTO creneau (id_terrain, date_creneau, heure_debut, heure_fin) VALUES
(1, '2026-12-05', '18:00:00', '19:00:00'),
(1, '2026-12-05', '19:00:00', '20:00:00'),
(1, '2026-12-05', '20:00:00', '21:00:00'),
(1, '2026-12-06', '10:00:00', '11:00:00'),
(1, '2026-12-06', '11:00:00', '12:00:00'),
(2, '2026-12-05', '18:00:00', '19:00:00'),
(2, '2026-12-05', '19:00:00', '20:00:00'),
(3, '2026-12-06', '10:00:00', '11:00:00');

-- Reservations de demonstration (utilisateurs : 2 = Sami, 3 = Karim)

-- Reservation 1 : CONFIRMEE - Terrain Synthetique 1, samedi 19h (WEEKEND/SOIR = 100)
--                 + Eclairage 30 + Arbitre 25 = 155 DT, payee par carte
INSERT INTO reservation (id, code, id_client, id_creneau, statut, montant_total, date_creation) VALUES
(1, 'R7K2M9QX', 2, 2, 'CONFIRMEE', 155.00, '2026-11-25 14:30:00');
INSERT INTO reservation_option (id_reservation, id_option, quantite, prix_unitaire) VALUES
(1, 1, 1, 30.00),
(1, 2, 1, 25.00);
INSERT INTO paiement (id_reservation, montant, mode, statut, date_paiement) VALUES
(1, 155.00, 'CARTE', 'REUSSI', '2026-11-25 14:32:00');
UPDATE creneau SET statut = 'RESERVE' WHERE id = 2;

-- Reservation 2 : CONFIRMEE - Terrain Synthetique 1, dimanche 10h (WEEKEND/JOUR = 80)
--                 + Vestiaires 15 = 95 DT, payee en especes
INSERT INTO reservation (id, code, id_client, id_creneau, statut, montant_total, date_creation) VALUES
(2, 'RB4N8D2L', 3, 4, 'CONFIRMEE', 95.00, '2026-11-26 09:10:00');
INSERT INTO reservation_option (id_reservation, id_option, quantite, prix_unitaire) VALUES
(2, 3, 1, 15.00);
INSERT INTO paiement (id_reservation, montant, mode, statut, date_paiement) VALUES
(2, 95.00, 'ESPECES', 'REUSSI', '2026-11-26 09:12:00');
UPDATE creneau SET statut = 'RESERVE' WHERE id = 4;

-- Reservation 3 : ANNULEE - Terrain Naturel 1, samedi 18h (WEEKEND/SOIR = 160)
--                 annulee a plus de 24 h : remboursement 100 %, creneau libere
INSERT INTO reservation (id, code, id_client, id_creneau, statut, montant_total, date_creation) VALUES
(3, 'RZ3X5P9C', 2, 6, 'ANNULEE', 160.00, '2026-11-24 18:00:00');
INSERT INTO paiement (id_reservation, montant, mode, statut, date_paiement) VALUES
(3, 160.00, 'CARTE', 'REMBOURSE', '2026-11-24 18:02:00');
INSERT INTO annulation (id_reservation, date_annulation, motif, par_stade, montant_rembourse) VALUES
(3, '2026-11-27 10:00:00', 'Annulation par le client (plus de 24 h avant)', FALSE, 160.00);
-- le creneau 6 reste DISPONIBLE (libere par l'annulation)

-- Creneau bloque par l'administrateur (maintenance)
UPDATE creneau SET statut = 'BLOQUE' WHERE id = 5;

INSERT INTO notification (id_utilisateur, message) VALUES
(2, 'Reservation R7K2M9QX confirmee : Terrain Synthetique 1, 05/12/2026 19:00.'),
(3, 'Reservation RB4N8D2L confirmee : Terrain Synthetique 1, 06/12/2026 10:00.'),
(2, 'Reservation RZ3X5P9C annulee : 160.00 DT rembourses.');

INSERT INTO journal (id_utilisateur, action, details, date_action) VALUES
(2, 'ANNULATION',      'Reservation RZ3X5P9C annulee par le client',          '2026-11-27 10:00:00'),
(2, 'REMBOURSEMENT',   'Reservation RZ3X5P9C : 160.00 DT rembourses (100 %)', '2026-11-27 10:00:00'),
(1, 'BLOCAGE_CRENEAU', 'Creneau 5 bloque (maintenance)',                      '2026-11-27 11:00:00');

-- ============================================================
-- VERIFICATION
-- ============================================================
SHOW TABLES;   -- 12 tables attendues

SELECT * FROM utilisateur;
SELECT * FROM terrain;
SELECT * FROM tarif;
SELECT * FROM parametre;
SELECT * FROM creneau;
SELECT * FROM option_payante;
SELECT * FROM reservation;
SELECT * FROM reservation_option;
SELECT * FROM paiement;
SELECT * FROM annulation;
SELECT * FROM notification;
SELECT * FROM journal;
