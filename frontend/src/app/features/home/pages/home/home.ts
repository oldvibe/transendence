import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { CityCard } from '@/features/cities/components/city-card/city-card';
import { MatchCard } from '@/features/matches/components/match-card/match-card';
import { Match } from '@/features/matches/models/match.model';

@Component({
  selector: 'app-home',
  imports: [CityCard, MatchCard, TranslocoDirective],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})

export class Home {
  isLoading = true;
  theme = 'dark';
  
  featuredMatches = [
    { homeTeam: 'Morocco', awayTeam: 'Portugal', homeImage: 'https://flagcdn.com/w160/ma.png', awayImage: 'https://flagcdn.com/w160/pt.png', matchDay: 'Today', matchTime: '18:00', city: 'Rabat', stadium: 'Prince Moulay Abdellah Stadium' },
    { homeTeam: 'Spain', awayTeam: 'Brazil', homeImage: 'https://flagcdn.com/w160/es.png', awayImage: 'https://flagcdn.com/w160/br.png', matchDay: 'Today', matchTime: '20:30', city: 'Casablanca', stadium: 'Stade Mohammed V' },
    { homeTeam: 'France', awayTeam: 'Argentina', homeImage: 'https://flagcdn.com/w160/fr.png', awayImage: 'https://flagcdn.com/w160/ar.png', matchDay: 'Tomorrow', matchTime: '21:00', city: 'Marrakesh', stadium: 'Marrakech Stadium' },
    { homeTeam: 'England', awayTeam: 'Senegal', homeImage: 'https://flagcdn.com/w160/gb-eng.png', awayImage: 'https://flagcdn.com/w160/sn.png', matchDay: 'Tomorrow', matchTime: '17:00', city: 'Tangier', stadium: 'Grand Stade de Tanger' },
    { homeTeam: 'Germany', awayTeam: 'Japan', homeImage: 'https://flagcdn.com/w160/de.png', awayImage: 'https://flagcdn.com/w160/jp.png', matchDay: 'Today', matchTime: '19:30', city: 'Agadir', stadium: 'Stade Adrar' },
    { homeTeam: 'Italy', awayTeam: 'Mexico', homeImage: 'https://flagcdn.com/w160/it.png', awayImage: 'https://flagcdn.com/w160/mx.png', matchDay: 'Tomorrow', matchTime: '16:30', city: 'Fes', stadium: 'Complexe Sportif de Fes' },
  ];
  cities = ['Marrakesh', 'Casablanca', 'Rabat', 'Agadir'];
  cityCards = [
    { name: 'Marrakesh', image: '/assets/images/hero/stadium-molay-abdellah.jpg', place: 'Medina rooftops', description: 'Lose yourself in ochre streets, rooftop sunsets, and the rhythm of Jemaa el-Fnaa. Marrakesh is a World Cup 2030 host city.', host: true },
    { name: 'Casablanca', image: '/assets/images/hero/stadium-molay-abdellah.jpg', place: 'Atlantic coast', description: 'A bold coastal city of art deco avenues, ocean air, and late-night energy. Casablanca is a World Cup 2030 host city.', host: true },
    { name: 'Rabat', image: '/assets/images/hero/stadium-molay-abdellah.jpg', place: 'Kasbah of the Udayas', description: 'Discover a calmer capital where ancient walls meet galleries, gardens, and the Bouregreg river. Rabat is a World Cup 2030 host city.', host: true },
    { name: 'Agadir', image: '/assets/images/hero/stadium-molay-abdellah.jpg', place: 'Agadir shoreline', description: 'Come for the wide beaches, stay for the relaxed surf culture and modern Amazigh spirit. Agadir is a World Cup 2030 host city.', host: true },
  ];
}

