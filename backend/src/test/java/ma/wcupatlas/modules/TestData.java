package ma.wcupatlas.modules;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.hotels.entity.HotelType;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.entity.MatchStage;
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.places.entity.PlaceType;
import ma.wcupatlas.modules.restaurants.entity.PriceRange;
import ma.wcupatlas.modules.restaurants.entity.Cuisine;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import ma.wcupatlas.modules.transport.entity.TransportMode;
import ma.wcupatlas.modules.transport.entity.TransportOption;

/**
 * Entity fixtures for T7 — every NOT NULL column of the Hibernate-created
 * schema gets a value. BigDecimal via the String constructor so the frozen
 * scales (coords 9,6 · rating 3,2 · price 12,2 · distance 7,2) hold exactly.
 */
public final class TestData {

	private TestData() {
	}

	// ------------------------------------------------------------------ city

	public static City city(String name, String slug) {
		City city = new City();
		city.setName(name);
		city.setSlug(slug);
		city.setStadiumName("Stadium " + name);
		city.setStadiumCapacity(45_000);
		city.setLat(new BigDecimal("33.573100"));
		city.setLon(new BigDecimal("-7.589800"));
		city.setDescription("City " + name);
		return city;
	}

	// ----------------------------------------------------------------- match

	public static Match match(City city, String code, Instant kickoff, MatchStage stage) {
		Match match = new Match();
		match.setCity(city);
		match.setMatchCode(code);
		match.setHomeTeam("Morocco");
		match.setAwayTeam("Netherlands");
		match.setKickoffAt(kickoff);
		match.setStage(stage);
		return match;
	}

	// ----------------------------------------------------------------- hotel

	/** Rating/dist/price strings kept explicit so boundary tests stay readable. */
	public static Hotel hotel(City city, String name, HotelType type, Integer stars,
			String pricePerNight, String ratingAvg, String distanceKm) {
		Hotel hotel = new Hotel();
		hotel.setCity(city);
		hotel.setName(name);
		hotel.setDescription("Hotel " + name);
		hotel.setImageUrl("img://" + slug(name));
		hotel.setLatitude(new BigDecimal("33.573100"));
		hotel.setLongitude(new BigDecimal("-7.589800"));
		hotel.setType(type);
		hotel.setStars(stars);
		hotel.setPricePerNight(new BigDecimal(pricePerNight));
		hotel.setRatingAvg(new BigDecimal(ratingAvg));
		hotel.setDistanceKm(new BigDecimal(distanceKm));
		return hotel;
	}

	// ------------------------------------------------------------ restaurant

	public static Restaurant restaurant(City city, String name, String cuisine,
			PriceRange priceRange, String ratingAvg, String distanceKm) {
		Restaurant restaurant = new Restaurant();
		restaurant.setCity(city);
		restaurant.setName(name);
		restaurant.setDescription("Restaurant " + name);
		restaurant.setImageUrl("img://" + slug(name));
		restaurant.setLatitude(new BigDecimal("33.573100"));
		restaurant.setLongitude(new BigDecimal("-7.589800"));
		restaurant.setCuisine(cuisineCode(cuisine));
		restaurant.setPriceRange(priceRange);
		restaurant.setRatingAvg(new BigDecimal(ratingAvg));
		restaurant.setDistanceKm(new BigDecimal(distanceKm));
		return restaurant;
	}

	// ------------------------------------------------------------- transport

	public static TransportOption transport(City city, String name, TransportMode mode,
			String fromArea, String toArea, String price, int durationMin) {
		TransportOption option = new TransportOption();
		option.setCity(city);
		option.setName(name);
		option.setDescription("Transport " + name);
		option.setImageUrl("img://" + slug(name));
		option.setLatitude(new BigDecimal("33.573100"));
		option.setLongitude(new BigDecimal("-7.589800"));
		option.setMode(mode);
		option.setLineName(mode == TransportMode.TAXI || mode == TransportMode.WALKING ? null : "Line " + name);
		option.setFromArea(fromArea);
		option.setToArea(toArea);
		option.setPrice(new BigDecimal(price));
		option.setDurationMin(durationMin);
		return option;
	}

	// ----------------------------------------------------------------- place

	public static Place place(City city, String name, PlaceType type) {
		Place place = new Place();
		place.setCity(city);
		place.setName(name);
		place.setDescription("Place " + name);
		place.setImageUrl("img://" + slug(name));
		place.setLatitude(new BigDecimal("33.573100"));
		place.setLongitude(new BigDecimal("-7.589800"));
		place.setType(type);
		return place;
	}

	/**
	 * Assigns a synthetic id for web-slice tests (T7.2): the id is normally
	 * generated on persist (T7.1), but mocked repositories never persist, so
	 * fixture objects used as findById return values need one up front.
	 */
	public static <T> T withId(T entity, UUID id) {
		org.springframework.test.util.ReflectionTestUtils.setField(entity, "id", id);
		return entity;
	}

	private static String slug(String name) {
		return name.toLowerCase().replace(' ', '-');
	}

	private static Cuisine cuisineCode(String cuisine) {
		return switch (cuisine.toUpperCase().replace(' ', '_')) {
			case "MOROCCAN" -> Cuisine.MOROCCAN;
			case "SEAFOOD" -> Cuisine.SEAFOOD;
			case "BURGERS", "FAST_FOOD" -> Cuisine.FAST_FOOD;
			case "CAFE" -> Cuisine.CAFE;
			default -> Cuisine.INTERNATIONAL;
		};
	}
}
