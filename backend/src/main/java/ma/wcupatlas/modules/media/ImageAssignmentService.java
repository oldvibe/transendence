package ma.wcupatlas.modules.media;

import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.restaurants.repository.RestaurantRepository;
import ma.wcupatlas.modules.places.repository.PlaceRepository;
import ma.wcupatlas.modules.user.dto.UserDto;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImageAssignmentService {
    private final ImageUploadService images;
    private final UserRepository users;
    private final CityRepository cities;
    private final HotelRepository hotels;
    private final RestaurantRepository restaurants;
    private final PlaceRepository places;
    private final EntityManager entityManager;

    public ImageAssignmentService(ImageUploadService images, UserRepository users, CityRepository cities,
            HotelRepository hotels, RestaurantRepository restaurants, PlaceRepository places, EntityManager entityManager) {
        this.images = images; this.users = users; this.cities = cities;
        this.hotels = hotels; this.restaurants = restaurants; this.places = places;
        this.entityManager = entityManager;
    }

    @Transactional
    public UserDto setAvatar(UUID userId, MultipartFile file) {
        var user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        entityManager.lock(user, LockModeType.PESSIMISTIC_WRITE);
        user.setImage(images.store(file, "avatar", userId));
        return UserDto.from(user);
    }

    @Transactional
    public UserDto removeAvatar(UUID userId) {
        var user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        entityManager.lock(user, LockModeType.PESSIMISTIC_WRITE);
        user.setImage(null);
        images.delete("avatar", userId);
        return UserDto.from(user);
    }

    @Transactional
    public String setCatalogImage(String type, UUID id, MultipartFile file) {
        return switch (type) {
            case "cities" -> {
                var city = cities.findById(id).orElseThrow(() -> new ResourceNotFoundException("City", id));
                entityManager.lock(city, LockModeType.PESSIMISTIC_WRITE);
                String url = images.store(file, type, id); city.setImageUrl(url); yield url;
            }
            case "hotels" -> {
                var hotel = hotels.findById(id).orElseThrow(() -> new ResourceNotFoundException("Hotel", id));
                entityManager.lock(hotel, LockModeType.PESSIMISTIC_WRITE);
                String url = images.store(file, type, id); hotel.setImageUrl(url); yield url;
            }
            case "restaurants" -> {
                var restaurant = restaurants.findById(id).orElseThrow(() -> new ResourceNotFoundException("Restaurant", id));
                entityManager.lock(restaurant, LockModeType.PESSIMISTIC_WRITE);
                String url = images.store(file, type, id); restaurant.setImageUrl(url); yield url;
            }
            case "places" -> {
                var place = places.findById(id).orElseThrow(() -> new ResourceNotFoundException("Place", id));
                entityManager.lock(place, LockModeType.PESSIMISTIC_WRITE);
                String url = images.store(file, type, id); place.setImageUrl(url); yield url;
            }
            default -> throw new ResourceNotFoundException("Unknown catalog type");
        };
    }

    @Transactional
    public void removeCatalogImage(String type, UUID id) {
        switch (type) {
            case "cities" -> {
                var city = cities.findById(id).orElseThrow(() -> new ResourceNotFoundException("City", id));
                entityManager.lock(city, LockModeType.PESSIMISTIC_WRITE); city.setImageUrl(null);
            }
            case "hotels" -> {
                var hotel = hotels.findById(id).orElseThrow(() -> new ResourceNotFoundException("Hotel", id));
                entityManager.lock(hotel, LockModeType.PESSIMISTIC_WRITE); hotel.setImageUrl(null);
            }
            case "restaurants" -> {
                var restaurant = restaurants.findById(id).orElseThrow(() -> new ResourceNotFoundException("Restaurant", id));
                entityManager.lock(restaurant, LockModeType.PESSIMISTIC_WRITE); restaurant.setImageUrl(null);
            }
            case "places" -> {
                var place = places.findById(id).orElseThrow(() -> new ResourceNotFoundException("Place", id));
                entityManager.lock(place, LockModeType.PESSIMISTIC_WRITE); place.setImageUrl(null);
            }
            default -> throw new ResourceNotFoundException("Unknown catalog type");
        }
        images.delete(type, id);
    }
}
