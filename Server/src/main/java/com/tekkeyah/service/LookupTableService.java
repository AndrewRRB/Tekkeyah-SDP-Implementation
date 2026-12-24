package com.tekkeyah.service;

import com.tekkeyah.exception.DuplicateResourceException;
import com.tekkeyah.exception.ResourceNotFoundException;
import com.tekkeyah.model.lookup.LookupEntry;
import com.tekkeyah.model.lookup.LookupType;
import com.tekkeyah.repository.LookupEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * ============================================================================
 * PATTERN : COMMAND (this class is the RECEIVER)
 * PART    : LookupTableService, in the COMMAND box of the diagram
 * ----------------------------------------------------------------------------
 * Does the real work on the lookup tables. It knows nothing about commands,
 * undo or admins. The other modules call requireAvailable(...) before they use a value.
 * ============================================================================
 */
@Service
@Transactional
public class LookupTableService {

    private final LookupEntryRepository repository;
    private final LookupUsage usage;

    public LookupTableService(LookupEntryRepository repository, LookupUsage usage) {
        this.repository = repository;
        this.usage = usage;
    }

    /** Inserts a new entry or stores the changes of an existing one. Names are unique per table. */
    public LookupEntry save(LookupEntry e) {
        requireFreeName(e);
        return repository.saveAndFlush(e);
    }

    /** Soft delete. Returns false, and changes nothing, when saved records still need the entry. */
    public boolean remove(LookupEntry e) {
        LookupEntry entry = current(e);
        entry.setInUse(usage.isUsed(entry) && !anotherEntryCovers(entry));
        if (entry.isInUse()) {
            return false;
        }
        entry.setDeleted(true);
        repository.saveAndFlush(entry);
        return true;
    }

    /** Takes back remove(e). The entry returns exactly as it was, active or not. */
    public void restore(LookupEntry e) {
        LookupEntry entry = current(e);
        requireFreeName(entry);
        entry.setDeleted(false);
        repository.saveAndFlush(entry);
    }

    @Transactional(readOnly = true)
    public List<LookupEntry> findAll(String type, boolean includeInactive) {
        return repository.findByType(LookupType.from(type).getEntityClass(), includeInactive);
    }

    /** Stops the request with a 409 when the admin deactivated or deleted this kind of value. */
    @Transactional(readOnly = true)
    public void requireAvailable(LookupType type, String kind) {
        if (repository.findByType(type.getEntityClass(), false).stream().noneMatch(e -> kind.equals(e.getKind()))) {
            throw new IllegalStateException(type.getLabel() + " \"" + kind.toLowerCase(Locale.ROOT).replace('_', ' ')
                    + "\" is not available right now");
        }
    }

    /** An entry the admin can still see; deleted ones count as missing. */
    @Transactional(readOnly = true)
    public LookupEntry find(int id) {
        return repository.findById(id).filter(e -> !e.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("lookup entry " + id + " not found"));
    }

    /**
     * The latest saved version of e. Commands stay in the history between requests,
     * so the object they hold may be older than the row.
     */
    @Transactional(readOnly = true)
    public LookupEntry current(LookupEntry e) {
        return repository.findById(e.getId())
                .orElseThrow(() -> new ResourceNotFoundException("lookup entry " + e.getId() + " not found"));
    }

    /** Two event types may share a kind; records of that kind only need one of them to stay. */
    private boolean anotherEntryCovers(LookupEntry entry) {
        return entry.getKind() != null
                && repository.findByType(entry.getType().getEntityClass(), false).stream()
                .anyMatch(other -> other.getId() != entry.getId() && entry.getKind().equals(other.getKind()));
    }

    private void requireFreeName(LookupEntry e) {
        if (repository.countSameName(e.getType().getEntityClass(), e.getName(), e.getId()) > 0) {
            throw new DuplicateResourceException(
                    e.getType().getLabel() + " \"" + e.getName() + "\" already exists");
        }
    }
}
