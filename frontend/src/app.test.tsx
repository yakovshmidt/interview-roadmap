import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { App } from './app';

describe('App', () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('renders the first Notion-backed learning slice', () => {
    render(<App />);

    expect(
      screen.getByRole('heading', {
        name: 'Interview Roadmap',
      }),
    ).toBeInTheDocument();
    expect(screen.getAllByRole('link', { name: /on LeetCode/ })).toHaveLength(7);
    expect(
      screen.getByRole('link', {
        name: 'Open 66. Plus One on LeetCode (opens in a new tab)',
      }),
    ).toHaveAttribute('target', '_blank');
    expect(screen.getByRole('progressbar', { name: 'Path progress' })).toBeInTheDocument();
    expect(screen.getByText('Time Complexity and Big O Notation')).toBeInTheDocument();
    expect(
      screen.getByText('What is the time complexity of accessing arr[k]?'),
    ).toBeInTheDocument();
  });

  it('persists completed checkpoints on this device', () => {
    const { unmount } = render(<App />);
    const material = screen.getByRole('checkbox', {
      name: /How to Solve LeetCode Problems Effectively/,
    });

    fireEvent.click(material);

    expect(screen.getByText('1/15 checkpoints done')).toBeInTheDocument();
    expect(window.localStorage.getItem('interview-roadmap.prototype-0.completed')).toContain(
      'material-effective-leetcode',
    );

    unmount();
    render(<App />);

    expect(
      screen.getByRole('checkbox', {
        name: /How to Solve LeetCode Problems Effectively/,
      }),
    ).toBeChecked();
  });

  it('reveals authored quiz answers and lets the learner mark them reviewed', () => {
    render(<App />);

    const firstQuestion = screen
      .getByText('What is the time complexity of accessing arr[k]?')
      .closest('article');

    if (firstQuestion === null) {
      throw new Error('Expected the first knowledge-check article to exist');
    }

    expect(
      within(firstQuestion).getByRole('group', {
        name: 'What is the time complexity of accessing arr[k]?',
      }),
    ).toBeInTheDocument();
    fireEvent.click(within(firstQuestion).getByText('Show answer'));
    expect(within(firstQuestion).getByText('O(1)')).toBeVisible();

    fireEvent.click(
      screen.getByRole('checkbox', {
        name: 'Mark reviewed: What is the time complexity of accessing arr[k]?',
      }),
    );
    expect(screen.getByText('1/15 checkpoints done')).toBeInTheDocument();
  });

  it('clears progress only after confirmation', () => {
    const confirmReset = vi.spyOn(window, 'confirm').mockReturnValue(false);
    render(<App />);

    fireEvent.click(screen.getByRole('checkbox', { name: /66. Plus One/ }));
    fireEvent.click(screen.getByRole('button', { name: 'Reset progress' }));

    expect(screen.getByText('1/15 checkpoints done')).toBeInTheDocument();
    expect(screen.getByRole('checkbox', { name: /66. Plus One/ })).toBeChecked();

    confirmReset.mockReturnValue(true);
    fireEvent.click(screen.getByRole('button', { name: 'Reset progress' }));

    expect(screen.getByText('0/15 checkpoints done')).toBeInTheDocument();
    expect(screen.getByRole('checkbox', { name: /66. Plus One/ })).not.toBeChecked();
  });
});
