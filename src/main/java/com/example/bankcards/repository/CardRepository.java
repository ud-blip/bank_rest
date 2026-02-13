package com.example.bankcards.repository;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, Long>, JpaSpecificationExecutor<Card> {


    Page<Card> findByUserId(Long userId, Pageable pageable);

    List<Card> findByStatusAndExpirationDateBefore(CardStatus status, LocalDate date);

    @Query("SELECT c FROM Card c WHERE c.user.id = :userId " +
            "AND (:status IS NULL OR c.status = :status) " +
            "AND (:cardHolder IS NULL OR LOWER(CAST(c.cardHolder AS string)) " +
            "LIKE LOWER(CONCAT('%', CAST(:cardHolder AS string), '%')))")
    Page<Card> findByUserIdWithFilters(@Param("userId") Long userId,
                                       @Param("status") CardStatus status,
                                       @Param("cardHolder") String cardHolder,
                                       Pageable pageable);

    boolean existsByCardNumberHash(String cardNumberHash);

    // Для того чтобы база заблокировала строку до конца транзакции
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Card c WHERE c.id = :id")
    Optional<Card> findByIdWithLock(@Param("id") Long id);

    List<Card> findByUserId(Long userId);
}
