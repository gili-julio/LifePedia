package com.lifepedia.api.user;

import com.lifepedia.api.shared.BusinessException;
import com.lifepedia.api.shared.NotFoundException;
import com.lifepedia.api.shared.image.ImageFile;
import com.lifepedia.api.user.UserDtos.HomeLayoutRequest;
import com.lifepedia.api.user.UserDtos.PreferencesRequest;
import com.lifepedia.api.user.UserDtos.UpdateProfileRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository repository;
    private final UserImageStore images;

    public UserService(UserRepository repository, UserImageStore images) {
        this.repository = repository;
        this.images = images;
    }

    @Transactional(readOnly = true)
    public User find(UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Usuário não encontrado."));
    }

    @Transactional
    public UserResponse updateProfile(UUID id, UpdateProfileRequest request) {
        User user = find(id);
        String username = Usernames.require(request.username());
        requireAvailable(username, id);
        user.setName(request.name().trim());
        user.setUsername(username);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updatePreferences(UUID id, PreferencesRequest request) {
        User user = locked(id);
        user.setPreferences(request.sidebarIcons(), request.hiddenModules());
        return UserResponse.from(user);
    }

    /** Ordem e cartões escondidos do Início (nome desconhecido ou repetido na ordem → 400; escondido repetido vale uma vez). */
    @Transactional
    public UserResponse updateHomeLayout(UUID id, HomeLayoutRequest request) {
        List<HomeCard> order = cards(request.order());
        if (order.size() != new HashSet<>(order).size()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Cartão repetido na ordem do Início.");
        }
        User user = locked(id);
        user.setHomeLayout(order, cards(request.hidden()));
        return UserResponse.from(user);
    }

    /** Aceite dos Termos e da Política (conta criada pelo Google ou versão nova). */
    @Transactional
    public UserResponse acceptTerms(UUID id, String version) {
        if (!LegalTerms.VERSION.equals(version)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Os termos foram atualizados. Recarregue a página e leia a versão nova.");
        }
        User user = find(id);
        user.acceptTerms(version);
        return UserResponse.from(user);
    }

    /** Troca a foto; a anterior sai do disco depois do commit. */
    @Transactional
    public UserResponse setImage(UUID id, byte[] bytes) {
        User user = find(id);
        String previous = user.getImageKey();
        user.setImageKey(images.save(bytes));
        images.deleteAfterCommit(previous);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse removeImage(UUID id) {
        User user = find(id);
        images.deleteAfterCommit(user.getImageKey());
        user.setImageKey(null);
        return UserResponse.from(user);
    }

    /** Foto de qualquer usuário para quem está logado. */
    @Transactional(readOnly = true)
    public ImageFile image(UUID id) {
        User user = find(id);
        if (user.getImageKey() == null) throw new NotFoundException("O usuário não tem foto.");
        return images.file(user.getImageKey());
    }

    /** Apaga a foto do disco quando a conta for excluída (depois do commit). */
    public void deleteImageAfterCommit(User user) {
        images.deleteAfterCommit(user.getImageKey());
    }

    /** 409 se outro usuário já usa o username. */
    public void requireAvailable(String username, UUID ignoreId) {
        repository.findByUsername(username)
                .filter(other -> !other.getId().equals(ignoreId))
                .ifPresent(other -> {
                    throw new BusinessException(HttpStatus.CONFLICT, "O nome de usuário @" + username + " já está em uso.");
                });
    }

    private User locked(UUID id) {
        return repository.lockById(id).orElseThrow(() -> new NotFoundException("Usuário não encontrado."));
    }

    private static List<HomeCard> cards(List<String> names) {
        return names.stream().map(name -> Arrays.stream(HomeCard.values()).filter(c -> c.name().equals(name)).findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST,
                        "Cartão do Início desconhecido. Recarregue a página e tente de novo."))).toList();
    }
}
