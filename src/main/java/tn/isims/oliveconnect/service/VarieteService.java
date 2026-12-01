package tn.isims.oliveconnect.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.dto.VarieteResponse;
import tn.isims.oliveconnect.entity.Variete;
import tn.isims.oliveconnect.repository.VarieteRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VarieteService {

    private final VarieteRepository varieteRepository;

    public List<VarieteResponse> listerVarietes() {
        return varieteRepository.findAllByOrderByNomAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private VarieteResponse toResponse(Variete v) {
        return new VarieteResponse(
                v.getId() != null ? v.getId().toHexString() : null,
                v.getCode(),
                v.getNom(),
                v.getTypeOlive(),
                v.getRendementMoyen(),
                v.getPeriodeRecolte()
        );
    }
}
