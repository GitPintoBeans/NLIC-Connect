
-- ============================================================
-- NLIC Connect
-- Database Migration: New Life Path Leadership Review
-- Author: James Pinto
-- Date: December 4, 2026
-- ============================================================

-- Purpose:
-- Introduces the PENDING_REVIEW status to support
-- leadership approval of member discipleship milestones.
--
-- Existing progress records, foreign keys, unique
-- constraints, and completion dates are preserved.
--
-- Prerequisites:
-- 1. Select the NLIC Connect database.
-- 2. Back up the new_life_path_progress table.
-- 3. Confirm the original status constraint exists.
--
-- Apply once to databases using the original constraint.

ALTER TABLE new_life_path_progress
    DROP CHECK chk_new_life_path_status,
    ADD CONSTRAINT chk_new_life_path_status_v2
        CHECK (
            status IN (
                'NOT_STARTED',
                'IN_PROGRESS',
                'PENDING_REVIEW',
                'COMPLETED'
            )
        );

-- Verification

SHOW CREATE TABLE new_life_path_progress;

SELECT
    status,
    COUNT(*) AS record_count
FROM new_life_path_progress
GROUP BY status;
