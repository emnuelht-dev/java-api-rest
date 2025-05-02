ALTER TABLE `negocio_table01` ADD COLUMN `coluna` varchar(20) NOT NULL;
ALTER TABLE `negocio_table01` ADD COLUMN `modificado` TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE `usuario_table01` DROP `email_do_cara`;
ALTER TABLE `usuario_table01` DROP `senha`;
