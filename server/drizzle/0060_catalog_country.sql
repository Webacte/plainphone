ALTER TABLE "phones" ADD COLUMN "catalog_country" text;--> statement-breakpoint
UPDATE "phones" SET "catalog_country" = 'dk' WHERE "timezone" = 'Europe/Copenhagen' AND "catalog_country" IS NULL;--> statement-breakpoint
UPDATE "phones" SET "catalog_country" = 'fr' WHERE "timezone" = 'Europe/Paris' AND "catalog_country" IS NULL;
