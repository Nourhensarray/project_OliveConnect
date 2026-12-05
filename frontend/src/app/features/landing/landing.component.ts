import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CartePubliqueComponent } from '../carte/carte-publique.component';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [RouterLink, CartePubliqueComponent],
  templateUrl: './landing.component.html',
  styleUrl: './landing.component.scss',
})
export class LandingComponent {}
