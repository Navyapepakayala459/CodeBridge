import { Moon, Sun } from 'lucide-react'
import { useTheme } from '../lib/useTheme'
import { IconButton } from './ui'

export function ThemeToggle() {
  const { theme, toggle } = useTheme()
  return <IconButton label={theme === 'dark' ? 'Use light theme' : 'Use dark theme'} icon={theme === 'dark' ? Sun : Moon} onClick={toggle} />
}
