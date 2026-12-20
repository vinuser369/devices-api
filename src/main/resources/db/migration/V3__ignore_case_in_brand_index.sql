-- The brand filter compares lower(brand), which the old index cannot be used for
DROP INDEX devices_brand_idx;
CREATE INDEX devices_brand_idx ON devices (lower(brand), creation_time, id);
