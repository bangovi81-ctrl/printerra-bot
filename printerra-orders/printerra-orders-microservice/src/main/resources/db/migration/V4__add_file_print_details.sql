-- Preserve all prior sizes and file contents; old mug positions were never recorded.
ALTER TABLE order_files
    ADD COLUMN mug_position VARCHAR(24) NOT NULL DEFAULT 'UNSPECIFIED',
    ADD COLUMN comment VARCHAR(1000) NOT NULL DEFAULT '';

ALTER TABLE order_files
    DROP CONSTRAINT order_files_print_size_check,
    ADD CONSTRAINT order_files_print_size_check CHECK (
        print_size IN ('A3','A4','A5','A6','NOT_APPLICABLE')
        OR print_size ~ '^CUSTOM:[1-9][0-9]{0,6}x[1-9][0-9]{0,6}$'
        OR print_size ~ '^HEIGHT:([1-9][0-9]{0,5}|1000000)$'
    ),
    ADD CONSTRAINT order_files_mug_position_check CHECK (
        mug_position IN ('OPPOSITE_HANDLE','BEHIND_HANDLE','IN_FRONT_OF_HANDLE','NOT_APPLICABLE','UNSPECIFIED')
    ),
    ADD CONSTRAINT order_files_mug_height_check CHECK (
        mug_position IN ('NOT_APPLICABLE','UNSPECIFIED') OR print_size LIKE 'HEIGHT:%'
    );
