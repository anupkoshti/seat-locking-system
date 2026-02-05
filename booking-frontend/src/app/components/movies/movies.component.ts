import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { MovieService } from '../../services/movie.service';
import { Movie, Show } from '../../models/movie.model';

@Component({
  selector: 'app-movies',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './movies.component.html',
  styleUrl: './movies.component.scss'
})
export class MoviesComponent implements OnInit {
  movies: Movie[] = [];
  isLoading = true;
  errorMessage = '';

  constructor(
    private movieService: MovieService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadMovies();
  }

  loadMovies(): void {
    this.movieService.getAllMovies().subscribe({
      next: (movies) => {
        this.movies = movies;
        this.isLoading = false;
      },
      error: (error) => {
        this.errorMessage = 'Failed to load movies';
        this.isLoading = false;
      }
    });
  }

  selectMovie(movie: Movie): void {
    this.router.navigate(['/seat-selection', movie.id]);
  }

  getDefaultPoster(): string {
    return 'https://via.placeholder.com/300x450/667eea/ffffff?text=Movie+Poster';
  }
}
