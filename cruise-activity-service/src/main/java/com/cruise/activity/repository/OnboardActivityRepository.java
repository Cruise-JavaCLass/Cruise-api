package com.cruise.activity.repository;

import com.cruise.activity.entity.OnboardActivity;
import com.cruise.activity.enums.ActivityStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface OnboardActivityRepository extends JpaRepository<OnboardActivity, Long> {

    List<OnboardActivity> findByTourIdAndActiveTrueOrderByActivityDateAscStartTimeAsc(Long tourId);

    List<OnboardActivity> findByTourIdAndDayNumberAndActiveTrueOrderByStartTimeAsc(Long tourId, Integer dayNumber);

    List<OnboardActivity> findByTourIdAndActivityDateAndActiveTrueOrderByStartTimeAsc(Long tourId, LocalDate activityDate);

    List<OnboardActivity> findByLocationAndActivityDateAndActiveTrue(String location, LocalDate activityDate);

    @Query("SELECT a FROM OnboardActivity a WHERE a.active = true AND a.status IN (:statuses) ORDER BY a.activityDate ASC, a.startTime ASC")
    List<OnboardActivity> findLiveActivities(@Param("statuses") Collection<ActivityStatus> statuses);

    long countByActiveTrueAndStatus(ActivityStatus status);

    long countByActiveTrueAndStatusIn(Collection<ActivityStatus> statuses);

    @Query("SELECT a.category, COUNT(a) FROM OnboardActivity a WHERE a.active = true AND a.category IS NOT NULL AND TRIM(a.category) <> '' GROUP BY a.category")
    List<Object[]> countActiveActivitiesGroupedByCategory();

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM OnboardActivity a WHERE a.id = :id")
    Optional<OnboardActivity> findByIdForUpdate(@Param("id") Long id);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM OnboardActivity a WHERE a.id = :id")
    Optional<OnboardActivity> findByIdWithLock(@Param("id") Long id);

    @Query("SELECT a FROM OnboardActivity a WHERE a.tourId = :tourId AND a.active = true " +
            "AND (:dayNumber IS NULL OR a.dayNumber = :dayNumber) " +
            "AND (:category IS NULL OR LOWER(a.category) = LOWER(CAST(:category AS string))) " +
            "AND (:keyword IS NULL OR LOWER(a.title) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%')) " +
            "     OR LOWER(a.location) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%')))")
    Page<OnboardActivity> findPagedActivities(
            @Param("tourId") Long tourId,
            @Param("dayNumber") Integer dayNumber,
            @Param("category") String category,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    @Query("SELECT COUNT(a) > 0 FROM OnboardActivity a WHERE a.active = true " +
            "AND a.location = :location " +
            "AND a.activityDate = :activityDate " +
            "AND (:excludeId IS NULL OR a.id <> :excludeId) " +
            "AND (a.startTime < :endTime AND a.endTime > :startTime)")
    boolean existsOverlappingActivity(
            @Param("location") String location,
            @Param("activityDate") LocalDate activityDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeId") Long excludeId
    );
}
