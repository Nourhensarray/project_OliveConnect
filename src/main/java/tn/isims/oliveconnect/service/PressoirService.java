package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.LocalisationDto;
import tn.isims.oliveconnect.dto.PressoirResponse;
import tn.isims.oliveconnect.entity.Pressoir;
import tn.isims.oliveconnect.repository.PressoirRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PressoirService {

    private final PressoirRepository pressoirRepository;

    public List<PressoirResponse> listerPressoirs() {
        return pressoirRepository.findAllByOrderByNomAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private PressoirResponse toResponse(Pressoir p) {
        LocalisationDto loc = p.getLocalisation() == null ? null : new LocalisationDto(
                p.getLocalisation().getX(),
                p.getLocalisation().getY()
        );
        return new PressoirResponse(
                p.getId() != null ? p.getId().toHexString() : null,
                p.getCode(),
                p.getNom(),
                p.getAdresse(),
                loc,
                p.getCapaciteJournaliere()
        );
    }
}
