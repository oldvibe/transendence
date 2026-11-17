import { Component, inject, OnInit, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
// import { API_CONFIG } from '@/core/api/api.config';
import { Match } from '../../models/match.model';
// import { MatchCard } from '@/features/matches/components/match-card/match-card';
import { DropdownComponent  } from '@/shared/components/dropdown/dropdown';
import {  FormControl, ReactiveFormsModule } from '@angular/forms';
import { NavLink } from '@/shared/models/nav.types';


@Component({
  selector: 'app-matches',
  templateUrl: './matches.html',
  styleUrl: './matches.scss',
  imports: [ReactiveFormsModule, DropdownComponent],
})

export class Matches {

  readonly links: NavLink[] = [
    { type: 'link', key: 'all', url: '/matches' },
    { type: 'link', key: 'upcoming', url: '/matches/upcoming' },
    { type: 'link', key: 'past', url: '/matches/past' },
    
    { type: 'link', key: 'upcoming', url: '/matches/upcoming' },
    { type: 'link', key: 'past', url: '/matches/past' },

    { type: 'link', key: 'upcoming', url: '/matches/upcoming' },
    { type: 'link', key: 'past', url: '/matches/past' },
  ];

}
