package com.iams.announcement.repository;

import com.iams.announcement.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    @Query("SELECT a FROM Announcement a JOIN FETCH a.createdBy ORDER BY a.createdAt DESC, a.id DESC")
    List<Announcement> findAllWithAuthor();

    @Query("SELECT a FROM Announcement a JOIN FETCH a.createdBy WHERE a.visible = true AND a.expiryDate >= :today ORDER BY a.expiryDate ASC, a.createdAt DESC, a.id DESC")
    List<Announcement> findActiveAnnouncements(@Param("today") LocalDate today);

    @Query("SELECT a FROM Announcement a JOIN FETCH a.createdBy WHERE a.id = :id")
    Optional<Announcement> findByIdWithAuthor(@Param("id") Long id);
}
