package com.tekkeyah.repository;

import com.tekkeyah.model.lookup.LookupEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** One repository for every lookup table; type picks the subclass. Deleted rows are left out. */
public interface LookupEntryRepository extends JpaRepository<LookupEntry, Integer> {

    @Query("""
            select e from LookupEntry e
            where type(e) = :type and e.deleted = false and (:includeInactive = true or e.active = true)
            order by e.name""")
    List<LookupEntry> findByType(@Param("type") Class<? extends LookupEntry> type,
                                 @Param("includeInactive") boolean includeInactive);

    @Query("""
            select count(e) from LookupEntry e
            where type(e) = :type and e.deleted = false and lower(e.name) = lower(:name) and e.id <> :ignoredId""")
    long countSameName(@Param("type") Class<? extends LookupEntry> type, @Param("name") String name,
                       @Param("ignoredId") int ignoredId);
}
