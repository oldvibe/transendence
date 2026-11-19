import { Component, inject, OnInit, signal } from '@angular/core';
// import { HttpClient } from '@angular/common/http';
// import { API_CONFIG } from '@/core/api/api.config';
// import { Match } from '../../models/match.model';
// import { MatchCard } from '@/features/matches/components/match-card/match-card';
import {  FormControl, ReactiveFormsModule } from '@angular/forms';
// import { NavLink } from '@/shared/models/nav.types';


@Component({
  selector: 'app-matches',
  templateUrl: './matches.html',
  styleUrl: './matches.scss',
  imports: [ReactiveFormsModule],
})

export class Matches {}
