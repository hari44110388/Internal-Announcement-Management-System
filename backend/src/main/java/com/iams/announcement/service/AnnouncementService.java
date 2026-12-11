package com.iams.announcement.service;

import com.iams.announcement.dto.AnnouncementRequest;
import com.iams.announcement.dto.AnnouncementResponse;
import com.iams.announcement.entity.Announcement;
import com.iams.announcement.entity.User;
import com.iams.announcement.exception.ResourceNotFoundException;
import com.iams.announcement.repository.AnnouncementRepository;
import com.iams.announcement.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;

    public AnnouncementService(AnnouncementRepository announcementRepository, UserRepository userRepository) {
        this.announcementRepository = announcementRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getAllAnnouncementsForAdmin() {
        LocalDate today = LocalDate.now();
        return announcementRepository.findAllWithAuthor().stream()
                .map(announcement -> toResponse(announcement, today))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getActiveAnnouncementsForEmployee() {
        LocalDate today = LocalDate.now();
        return announcementRepository.findActiveAnnouncements(today).stream()
                .map(announcement -> toResponse(announcement, today))
                .toList();
    }

    @Transactional(readOnly = true)
    public AnnouncementResponse getAnnouncementById(Long id) {
        Announcement announcement = announcementRepository.findByIdWithAuthor(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found with id: " + id));
        return toResponse(announcement, LocalDate.now());
    }

    @Transactional
    public AnnouncementResponse createAnnouncement(AnnouncementRequest request, Long authorUserId) {
        User author = userRepository.findById(authorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Author user not found."));

        Announcement announcement = new Announcement();
        announcement.setTitle(request.title().trim());
        announcement.setDescription(request.description().trim());
        announcement.setExpiryDate(request.expiryDate());
        announcement.setVisible(request.visible() == null || request.visible());
        announcement.setCreatedBy(author);

        Announcement saved = announcementRepository.save(announcement);
        return toResponse(saved, LocalDate.now());
    }

    @Transactional
    public AnnouncementResponse updateAnnouncement(Long id, AnnouncementRequest request) {
        Announcement announcement = announcementRepository.findByIdWithAuthor(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found with id: " + id));

        announcement.setTitle(request.title().trim());
        announcement.setDescription(request.description().trim());
        announcement.setExpiryDate(request.expiryDate());
        if (request.visible() != null) {
            announcement.setVisible(request.visible());
        }

        Announcement saved = announcementRepository.save(announcement);
        return toResponse(saved, LocalDate.now());
    }

    @Transactional
    public AnnouncementResponse updateVisibility(Long id, boolean visible) {
        Announcement announcement = announcementRepository.findByIdWithAuthor(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found with id: " + id));
        announcement.setVisible(visible);
        Announcement saved = announcementRepository.save(announcement);
        return toResponse(saved, LocalDate.now());
    }

    @Transactional
    public void deleteAnnouncement(Long id) {
        Announcement announcement = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found with id: " + id));
        announcementRepository.delete(announcement);
    }

    private AnnouncementResponse toResponse(Announcement announcement, LocalDate today) {
        boolean expired = announcement.getExpiryDate().isBefore(today);
        boolean active = announcement.isVisible() && !expired;
        String status = expired ? "EXPIRED" : (announcement.isVisible() ? "ACTIVE" : "HIDDEN");
        return new AnnouncementResponse(
                announcement.getId(),
                announcement.getTitle(),
                announcement.getDescription(),
                announcement.getExpiryDate(),
                announcement.isVisible(),
                expired,
                active,
                status,
                announcement.getCreatedBy().getFullName(),
                announcement.getCreatedAt(),
                announcement.getUpdatedAt()
        );
    }
}
