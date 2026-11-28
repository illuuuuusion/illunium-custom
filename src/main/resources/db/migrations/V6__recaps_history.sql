-- Patch v1.6: time-bucketed community statistics, immutable recap archive and history milestones.
CREATE TABLE stats_meta (
    key TEXT PRIMARY KEY,
    value INTEGER NOT NULL
);

-- 30-minute UTC buckets; every recap cut-off (local :00/:30) is a bucket boundary. player_uuid '*' holds the
-- community-wide concurrent peak (metric 'peak', MAX instead of SUM).
CREATE TABLE stat_buckets (
    bucket_start INTEGER NOT NULL,
    player_uuid TEXT NOT NULL,
    metric TEXT NOT NULL,
    value INTEGER NOT NULL CHECK (value >= 0),
    PRIMARY KEY (bucket_start, player_uuid, metric)
) WITHOUT ROWID;

CREATE TABLE recaps (
    kind TEXT NOT NULL CHECK (kind IN ('daily', 'weekly', 'monthly')),
    period_end INTEGER NOT NULL,
    period_start INTEGER NOT NULL CHECK (period_start < period_end),
    tracked_from INTEGER NOT NULL CHECK (tracked_from >= period_start AND tracked_from <= period_end),
    late INTEGER NOT NULL CHECK (late IN (0, 1)),
    peak_players INTEGER NOT NULL CHECK (peak_players >= 0),
    created_at INTEGER NOT NULL,
    PRIMARY KEY (kind, period_end)
);

CREATE TABLE recap_values (
    kind TEXT NOT NULL,
    period_end INTEGER NOT NULL,
    player_uuid TEXT NOT NULL,
    metric TEXT NOT NULL,
    value INTEGER NOT NULL CHECK (value > 0),
    PRIMARY KEY (kind, period_end, player_uuid, metric),
    FOREIGN KEY (kind, period_end) REFERENCES recaps (kind, period_end)
) WITHOUT ROWID;

CREATE TABLE history_milestones (
    milestone TEXT PRIMARY KEY,
    reached_at INTEGER NOT NULL,
    value INTEGER NOT NULL
);

CREATE TRIGGER recaps_immutable BEFORE UPDATE ON recaps
BEGIN SELECT RAISE(ABORT, 'archived recaps are immutable'); END;
CREATE TRIGGER recaps_undeletable BEFORE DELETE ON recaps
BEGIN SELECT RAISE(ABORT, 'archived recaps are immutable'); END;
CREATE TRIGGER recap_values_immutable BEFORE UPDATE ON recap_values
BEGIN SELECT RAISE(ABORT, 'archived recaps are immutable'); END;
CREATE TRIGGER recap_values_undeletable BEFORE DELETE ON recap_values
BEGIN SELECT RAISE(ABORT, 'archived recaps are immutable'); END;
CREATE TRIGGER milestones_immutable BEFORE UPDATE ON history_milestones
BEGIN SELECT RAISE(ABORT, 'milestones are immutable'); END;
