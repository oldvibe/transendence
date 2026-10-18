import { Component, HostListener } from '@angular/core';
import { CommonModule } from '@angular/common';

type Match = {
  id: number;
  stage: string;
  date: string;
  time: string;
  home: string;
  away: string;
  homeCode: string;
  awayCode: string;
  stadium: string;
  city: string;
  status: string;
};

type Destination = {
  id: number;
  name: string;
  region: string;
  description: string;
  image: string;
  tags: string[];
  spotlight?: string;
};

@Component({
  selector: 'am-root',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent {
  theme: 'dark' | 'light' = 'dark';
  mobileMenuOpen = false;
  showAllMatches = false;
  showAllCities = false;
  selectedMatch: Match | null = null;
  selectedDestination: Destination | null = null;
  plannerOpen = false;
  toastMessage = '';
  toastTimer: ReturnType<typeof setTimeout> | undefined;
  tripItems: string[] = [];

  readonly matches: Match[] = [
    {
      id: 1, stage: 'GROUP STAGE', date: '14 JUN', time: '18:00',
      home: 'Morocco', away: 'Portugal', homeCode: 'MAR', awayCode: 'POR',
      stadium: 'Stade Mohammed V', city: 'Casablanca', status: 'Featured'
    },
    {
      id: 2, stage: 'GROUP STAGE', date: '17 JUN', time: '20:00',
      home: 'Spain', away: 'Japan', homeCode: 'ESP', awayCode: 'JPN',
      stadium: 'Grand Stade de Tanger', city: 'Tangier', status: 'Upcoming'
    },
    {
      id: 3, stage: 'GROUP STAGE', date: '21 JUN', time: '17:00',
      home: 'France', away: 'Senegal', homeCode: 'FRA', awayCode: 'SEN',
      stadium: 'Stade de Marrakech', city: 'Marrakech', status: 'Upcoming'
    },
    {
      id: 4, stage: 'GROUP STAGE', date: '24 JUN', time: '19:00',
      home: 'Argentina', away: 'Denmark', homeCode: 'ARG', awayCode: 'DEN',
      stadium: 'Stade Adrar', city: 'Agadir', status: 'Upcoming'
    },
    {
      id: 5, stage: 'GROUP STAGE', date: '27 JUN', time: '16:00',
      home: 'Brazil', away: 'Croatia', homeCode: 'BRA', awayCode: 'CRO',
      stadium: 'Complexe Sportif de Fès', city: 'Fes', status: 'Upcoming'
    }
  ];

  readonly destinations: Destination[] = [
    {
      id: 1, name: 'Casablanca', region: 'THE ATLANTIC COAST',
      description: 'Big-city energy, ocean air, and iconic architecture.',
      image: 'https://images.unsplash.com/photo-1577147443647-81856d5159a7?auto=format&fit=crop&w=1200&q=85',
      tags: ['City life', 'Coast'], spotlight: '01'
    },
    {
      id: 2, name: 'Marrakech', region: 'THE RED CITY',
      description: 'Get lost in the medina, then find your way to the next adventure.',
      image: 'https://images.unsplash.com/photo-1597212618440-806262de4f6b?auto=format&fit=crop&w=1200&q=85',
      tags: ['Culture', 'Food'], spotlight: '02'
    },
    {
      id: 3, name: 'Tangier', region: 'WHERE TWO WORLDS MEET',
      description: 'Mediterranean views, creative corners, and a city in motion.',
      image: 'https://images.unsplash.com/photo-1539020140153-e479b8c22e70?auto=format&fit=crop&w=1200&q=85',
      tags: ['Coast', 'Culture'], spotlight: '03'
    },
    {
      id: 4, name: 'Agadir', region: 'SUNSHINE & SURF',
      description: 'A laid-back coastal base for long days and late kick-offs.',
      image: 'https://images.unsplash.com/photo-1510414842594-a61c69b5ae57?auto=format&fit=crop&w=1200&q=85',
      tags: ['Beach', 'Outdoors'], spotlight: '04'
    }
  ];

  readonly discussions = [
    {
      channel: 'CASABLANCA · TRAVEL TIPS',
      title: 'First time in Casablanca — what should I know?',
      author: 'Youssef A.',
      replies: 24,
      time: '12 min ago',
      avatar: 'YA',
      color: 'mint'
    },
    {
      channel: 'FAN MEETUPS',
      title: 'Anyone planning a Morocco road trip between matches?',
      author: 'Lina R.',
      replies: 18,
      time: '38 min ago',
      avatar: 'LR',
      color: 'orange'
    },
    {
      channel: 'MATCH DAY',
      title: 'Your essential match-day checklist',
      author: 'AtlasMatch team',
      replies: 9,
      time: '1 hr ago',
      avatar: 'AM',
      color: 'purple'
    }
  ];

  constructor() {
    try {
      const savedTheme = localStorage.getItem('atlasmatch-theme');
      if (savedTheme === 'light' || savedTheme === 'dark') this.theme = savedTheme;
      const savedItems = localStorage.getItem('atlasmatch-trip-items');
      if (savedItems) this.tripItems = JSON.parse(savedItems) as string[];
    } catch {
      // Storage can be unavailable in private or restricted browsing contexts.
    }
    this.applyTheme();
  }

  get visibleMatches(): Match[] {
    return this.showAllMatches ? this.matches : this.matches.slice(0, 3);
  }

  get visibleDestinations(): Destination[] {
    return this.showAllCities ? this.destinations : this.destinations.slice(0, 3);
  }

  get isSelectedDestinationSaved(): boolean {
    return !!this.selectedDestination && this.tripItems.includes(this.selectedDestination.name);
  }

  toggleTheme(): void {
    this.theme = this.theme === 'dark' ? 'light' : 'dark';
    try {
      localStorage.setItem('atlasmatch-theme', this.theme);
    } catch {}
    this.applyTheme();
  }

  private applyTheme(): void {
    document.documentElement.dataset['theme'] = this.theme;
    document.documentElement.style.colorScheme = this.theme;
  }

  toggleMobileMenu(): void {
    this.mobileMenuOpen = !this.mobileMenuOpen;
  }

  closeMobileMenu(): void {
    this.mobileMenuOpen = false;
  }

  toggleMatches(): void {
    this.showAllMatches = !this.showAllMatches;
  }

  toggleCities(): void {
    this.showAllCities = !this.showAllCities;
  }

  openMatch(match: Match): void {
    this.selectedMatch = match;
    this.selectedDestination = null;
    this.plannerOpen = false;
  }

  openDestination(destination: Destination): void {
    this.selectedDestination = destination;
    this.selectedMatch = null;
    this.plannerOpen = false;
  }

  openPlanner(): void {
    this.plannerOpen = true;
    this.selectedMatch = null;
    this.selectedDestination = null;
  }

  closeOverlay(): void {
    this.selectedMatch = null;
    this.selectedDestination = null;
    this.plannerOpen = false;
  }

  addDestinationToTrip(destination: Destination): void {
    if (this.tripItems.includes(destination.name)) {
      this.notify(`${destination.name} is already in your trip.`);
      return;
    }
    this.tripItems = [...this.tripItems, destination.name];
    this.persistTrip();
    this.notify(`${destination.name} added to your trip.`);
  }

  removeTripItem(name: string): void {
    this.tripItems = this.tripItems.filter(item => item !== name);
    this.persistTrip();
    this.notify(`${name} removed from your trip.`);
  }

  private persistTrip(): void {
    try {
      localStorage.setItem('atlasmatch-trip-items', JSON.stringify(this.tripItems));
    } catch {}
  }

  notify(message: string): void {
    this.toastMessage = message;
    if (this.toastTimer) clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => this.toastMessage = '', 3200);
  }

  openCommunity(): void {
    this.notify('Community preview — discussion pages are coming next.');
  }

  scrollToCities(): void {
    this.closeOverlay();
    document.getElementById('cities')?.scrollIntoView({ behavior: 'smooth' });
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.closeOverlay();
    this.mobileMenuOpen = false;
  }
}
