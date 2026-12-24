package com.tekkeyah.service;

import com.tekkeyah.model.entity.DonationType;
import com.tekkeyah.model.entity.LookupEntry;
import com.tekkeyah.repository.DonationTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * PART : LookupTableService, the "lookups" attribute of DonationServiceFacade
 *
 * Finds the active row a request refers to. The diagram's save / remove /
 * restore / findAll (receiver of the admin commands) are added with the admin
 * panel.
 */
@Service
@Transactional(readOnly = true)
public class LookupTableService {

    private final DonationTypeRepository donationTypes;

    public LookupTableService(DonationTypeRepository donationTypes) {
        this.donationTypes = donationTypes;
    }

    public DonationType donationType(String kind) {
        return donationTypes.findByKind(kind)
                .filter(LookupEntry::isActive)
                .orElseThrow(() -> new IllegalStateException("donation type " + kind + " is not available right now"));
    }
}
